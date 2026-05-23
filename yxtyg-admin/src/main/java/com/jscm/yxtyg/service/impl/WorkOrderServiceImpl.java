package com.jscm.yxtyg.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.jscm.yxtyg.common.PageResult;
import com.jscm.yxtyg.dto.WorkOrderExcelDTO;
import com.jscm.yxtyg.dto.WorkOrderQueryDTO;
import com.jscm.yxtyg.entity.SolutionHistory;
import com.jscm.yxtyg.entity.WorkOrder;
import com.jscm.yxtyg.exception.BusinessException;
import com.jscm.yxtyg.mapper.WorkOrderMapper;
import com.jscm.yxtyg.service.SolutionHistoryService;
import com.jscm.yxtyg.service.VectorStoreService;
import com.jscm.yxtyg.service.WorkOrderService;
import com.jscm.yxtyg.util.WorkOrderExcelParser;
import com.jscm.yxtyg.vo.WorkOrderDetailVO;
import com.jscm.yxtyg.vo.WorkOrderListVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 工单服务实现类
 */
@Slf4j
@Service
public class WorkOrderServiceImpl extends ServiceImpl<WorkOrderMapper, WorkOrder> implements WorkOrderService {

    /** 状态常量：关闭 */
    private static final String STATUS_CLOSED = "关闭";
    /** 状态常量：已回复 */
    private static final String STATUS_REPLIED = "已回复";

    @Autowired
    private SolutionHistoryService solutionHistoryService;

    @Autowired
    private WorkOrderExcelParser excelParser;

    @Autowired
    private VectorStoreService vectorStoreService;

    @Override
    public PageResult<WorkOrderListVO> queryPage(WorkOrderQueryDTO queryDTO) {
        log.debug("查询工单列表，条件：{}", queryDTO);

        LambdaQueryWrapper<WorkOrder> wrapper = new LambdaQueryWrapper<>();

        // 问题编号模糊查询
        if (StringUtils.hasText(queryDTO.getOrderNo())) {
            wrapper.like(WorkOrder::getOrderNo, queryDTO.getOrderNo());
        }
        // 发起人姓名模糊查询
        if (StringUtils.hasText(queryDTO.getInitiatorName())) {
            wrapper.like(WorkOrder::getInitiatorName, queryDTO.getInitiatorName());
        }
        // 地市精确查询
        if (StringUtils.hasText(queryDTO.getCity())) {
            wrapper.eq(WorkOrder::getCity, queryDTO.getCity());
        }
        // 月份筛选（问题编号前6位匹配）
        if (StringUtils.hasText(queryDTO.getMonth())) {
            wrapper.likeRight(WorkOrder::getOrderNo, queryDTO.getMonth());
        }
        // 状态精确查询
        if (StringUtils.hasText(queryDTO.getStatus())) {
            wrapper.eq(WorkOrder::getStatus, queryDTO.getStatus());
        }
        // 关键词模糊搜索工单内容
        if (StringUtils.hasText(queryDTO.getKeyword())) {
            wrapper.and(w -> w.like(WorkOrder::getContent, queryDTO.getKeyword())
                    .or().like(WorkOrder::getOrderNo, queryDTO.getKeyword())
                    .or().like(WorkOrder::getInitiatorName, queryDTO.getKeyword()));
        }

        // 排序：优先展示非"关闭"和"已回复"的，然后按问题编号降序、地市排序
        wrapper.last("ORDER BY CASE WHEN status = '" + STATUS_CLOSED + "' THEN 2 WHEN status = '" + STATUS_REPLIED + "' THEN 1 ELSE 0 END, order_no DESC, city ASC");

        Page<WorkOrder> page = new Page<>(queryDTO.getCurrent(), queryDTO.getSize());
        Page<WorkOrder> result = this.page(page, wrapper);

        // 转换为VO
        List<WorkOrderListVO> voList = result.getRecords().stream().map(workOrder -> {
            WorkOrderListVO vo = new WorkOrderListVO();
            BeanUtils.copyProperties(workOrder, vo);
            return vo;
        }).collect(Collectors.toList());

        log.info("查询工单列表完成，共{}条记录", result.getTotal());
        return PageResult.of(result.getTotal(), result.getCurrent(), result.getSize(), voList);
    }

    @Override
    public WorkOrderDetailVO getDetail(Long id) {
        log.debug("获取工单详情，ID：{}", id);

        WorkOrder workOrder = this.getById(id);
        if (workOrder == null) {
            log.warn("工单不存在，ID：{}", id);
            return null;
        }

        WorkOrderDetailVO vo = new WorkOrderDetailVO();
        BeanUtils.copyProperties(workOrder, vo);

        // 查询解决方案历史列表
        List<SolutionHistory> historyList = solutionHistoryService.listByWorkOrderId(id);
        List<WorkOrderDetailVO.SolutionHistoryVO> historyVOList = historyList.stream()
                .map(history -> {
                    WorkOrderDetailVO.SolutionHistoryVO historyVO = new WorkOrderDetailVO.SolutionHistoryVO();
                    BeanUtils.copyProperties(history, historyVO);
                    return historyVO;
                }).collect(Collectors.toList());
        vo.setSolutionHistoryList(historyVOList);

        log.debug("获取工单详情成功，问题编号：{}", workOrder.getOrderNo());
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> importExcel(MultipartFile file) {
        log.info("开始导入工单Excel，文件名：{}，大小：{}字节", file.getOriginalFilename(), file.getSize());

        Map<String, Object> result = new HashMap<>();
        int insertCount = 0;
        int updateCount = 0;
        int skipCount = 0;
        List<String> failMessages = new ArrayList<>();
        List<Long> syncWorkOrderIds = new ArrayList<>();

        // 解析Excel文件
        WorkOrderExcelParser.ParseResult parseResult = excelParser.parse(file);
        
        if (!parseResult.getFailMessages().isEmpty()) {
            result.put("success", false);
            result.put("message", parseResult.getFailMessages().get(0));
            return result;
        }

        List<WorkOrderExcelDTO> dataList = parseResult.getSuccessList();
        log.info("解析完成，共{}条数据待处理", dataList.size());

        // 批量查询已存在的工单（避免N+1查询）
        List<String> orderNoList = dataList.stream().map(WorkOrderExcelDTO::getOrderNo).distinct().collect(Collectors.toList());
        Map<String, WorkOrder> existingOrderMap = new HashMap<>();
        if (!orderNoList.isEmpty()) {
            // 由于需要按 updatedAt 取最新的一条，先批量查询所有匹配的工单
            LambdaQueryWrapper<WorkOrder> batchWrapper = new LambdaQueryWrapper<>();
            batchWrapper.in(WorkOrder::getOrderNo, orderNoList);
            batchWrapper.orderByDesc(WorkOrder::getUpdatedAt);
            List<WorkOrder> existingOrders = this.list(batchWrapper);
            // 按 orderNo 分组，保留 updatedAt 最新的一条（因为已按 updatedAt 降序）
            for (WorkOrder order : existingOrders) {
                existingOrderMap.putIfAbsent(order.getOrderNo(), order);
            }
            log.debug("批量查询到{}个已有工单", existingOrderMap.size());
        }

        for (WorkOrderExcelDTO dto : dataList) {
            try {
                String orderNo = dto.getOrderNo();
                String status = dto.getStatus();

                // 从缓存Map中获取已有工单
                WorkOrder existingOrder = existingOrderMap.get(orderNo);

                if (existingOrder != null) {
                    if (!hasWorkOrderChanged(existingOrder, dto)) {
                        log.debug("工单无变化，跳过：{}", orderNo);
                        skipCount++;
                        continue;
                    }

                    log.debug("工单存在且有变化，更新：{}, 原状态：{}，新状态：{}", orderNo, existingOrder.getStatus(), status);
                    updateWorkOrderFromDTO(existingOrder, dto);
                    this.updateById(existingOrder);

                    refreshSolutionHistory(existingOrder.getId(), orderNo, dto.getSolutionHistoryStr());
                    syncWorkOrderIds.add(existingOrder.getId());
                    updateCount++;
                } else {
                    // 新增工单
                    WorkOrder newOrder = new WorkOrder();
                    updateWorkOrderFromDTO(newOrder, dto);
                    newOrder.setCreatedAt(LocalDateTime.now());
                    newOrder.setUpdatedAt(LocalDateTime.now());
                    this.save(newOrder);

                    refreshSolutionHistory(newOrder.getId(), orderNo, dto.getSolutionHistoryStr());
                    syncWorkOrderIds.add(newOrder.getId());
                    insertCount++;
                    log.debug("新增工单：{}", orderNo);
                }
            } catch (Exception e) {
                log.error("处理工单失败：{}", dto.getOrderNo(), e);
                failMessages.add("处理工单失败：" + dto.getOrderNo() + "，原因：" + e.getMessage());
            }
        }

        result.put("success", true);
        result.put("insertCount", insertCount);
        result.put("updateCount", updateCount);
        result.put("skipCount", skipCount);
        result.put("failCount", failMessages.size());
        result.put("failMessages", failMessages);
        result.put("message", String.format("导入完成！新增%d条，更新%d条，跳过%d条，失败%d条", 
                insertCount, updateCount, skipCount, failMessages.size()));

        runAfterCommit(() -> syncWorkOrderIds.forEach(vectorStoreService::syncWorkOrderById));

        log.info("导入工单完成，新增：{}，更新：{}，跳过：{}，失败：{}", 
                insertCount, updateCount, skipCount, failMessages.size());
        return result;
    }

    /**
     * 从DTO更新工单实体
     */
    private void updateWorkOrderFromDTO(WorkOrder workOrder, WorkOrderExcelDTO dto) {
        workOrder.setOrderNo(dto.getOrderNo());
        workOrder.setDeclarePhone(dto.getDeclarePhone());
        workOrder.setHandleUnit(dto.getHandleUnit());
        workOrder.setHandlerName(dto.getHandlerName());
        workOrder.setCity(dto.getCity());
        workOrder.setCreateTimeStr(dto.getCreateTimeStr());
        workOrder.setInitiatorName(dto.getInitiatorName());
        workOrder.setHandleSatisfactionScore(dto.getHandleSatisfactionScore());
        workOrder.setDispatchSatisfactionScore(dto.getDispatchSatisfactionScore());
        workOrder.setUnsatisfiedReason(dto.getUnsatisfiedReason());
        workOrder.setStatus(dto.getStatus());
        workOrder.setSolutionHistoryStr(dto.getSolutionHistoryStr());
        workOrder.setContent(dto.getContent());
        workOrder.setUpdatedAt(LocalDateTime.now());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteWorkOrder(Long id) {
        log.info("删除工单，ID：{}", id);
        WorkOrder workOrder = this.getById(id);
        if (workOrder == null) {
            throw new BusinessException(400, "工单不存在");
        }
        // 先删除关联的解决方案历史
        solutionHistoryService.deleteByWorkOrderId(id);
        // 再删除工单
        this.removeById(id);
        runAfterCommit(() -> vectorStoreService.removeByOrderNo(workOrder.getOrderNo()));
        log.info("删除工单成功，ID：{}", id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchDeleteWorkOrder(List<Long> ids) {
        log.info("批量删除工单，共{}条", ids.size());
        List<WorkOrder> workOrders = this.listByIds(ids);
        solutionHistoryService.deleteByWorkOrderIds(ids);
        this.removeByIds(ids);
        runAfterCommit(() -> workOrders.forEach(item -> vectorStoreService.removeByOrderNo(item.getOrderNo())));
        log.info("批量删除工单成功");
    }

    private boolean hasWorkOrderChanged(WorkOrder workOrder, WorkOrderExcelDTO dto) {
        return !Objects.equals(workOrder.getDeclarePhone(), dto.getDeclarePhone())
                || !Objects.equals(workOrder.getHandleUnit(), dto.getHandleUnit())
                || !Objects.equals(workOrder.getHandlerName(), dto.getHandlerName())
                || !Objects.equals(workOrder.getCity(), dto.getCity())
                || !Objects.equals(workOrder.getCreateTimeStr(), dto.getCreateTimeStr())
                || !Objects.equals(workOrder.getInitiatorName(), dto.getInitiatorName())
                || !Objects.equals(workOrder.getHandleSatisfactionScore(), dto.getHandleSatisfactionScore())
                || !Objects.equals(workOrder.getDispatchSatisfactionScore(), dto.getDispatchSatisfactionScore())
                || !Objects.equals(workOrder.getUnsatisfiedReason(), dto.getUnsatisfiedReason())
                || !Objects.equals(workOrder.getStatus(), dto.getStatus())
                || !Objects.equals(workOrder.getSolutionHistoryStr(), dto.getSolutionHistoryStr())
                || !Objects.equals(workOrder.getContent(), dto.getContent());
    }

    private void refreshSolutionHistory(Long workOrderId, String orderNo, String solutionHistoryStr) {
        solutionHistoryService.deleteByWorkOrderId(workOrderId);
        List<SolutionHistory> historyList = excelParser.parseSolutionHistory(solutionHistoryStr, orderNo);
        if (!historyList.isEmpty()) {
            historyList.forEach(h -> h.setWorkOrderId(workOrderId));
            solutionHistoryService.saveBatch(historyList);
        }
    }

    @Override
    public List<String> listStatusOptions() {
        List<String> statuses = baseMapper.selectDistinctStatus();
        log.info("查询工单状态选项，共{}种", statuses.size());
        return statuses;
    }

    private void runAfterCommit(Runnable runnable) {
        org.springframework.transaction.support.TransactionSynchronizationManager.registerSynchronization(
                new org.springframework.transaction.support.TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        runnable.run();
                    }
                }
        );
    }
}
