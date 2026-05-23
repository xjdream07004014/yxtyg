package com.jscm.yxtyg.service.impl;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.read.listener.ReadListener;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.jscm.yxtyg.common.PageResult;
import com.jscm.yxtyg.common.constants.WorkloadStatus;
import com.jscm.yxtyg.config.UserContext;
import com.jscm.yxtyg.dto.WorkloadDemandExcelDTO;
import com.jscm.yxtyg.dto.WorkloadDemandQueryDTO;
import com.jscm.yxtyg.dto.WorkloadFinalFillDTO;
import com.jscm.yxtyg.entity.WorkloadDemand;
import com.jscm.yxtyg.entity.WorkloadReminder;
import com.jscm.yxtyg.exception.BusinessException;
import com.jscm.yxtyg.mapper.WorkloadDemandMapper;
import com.jscm.yxtyg.service.WorkloadDemandService;
import com.jscm.yxtyg.service.WorkloadReminderService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 工作量核定需求服务实现类
 */
@Slf4j
@Service
public class WorkloadDemandServiceImpl extends ServiceImpl<WorkloadDemandMapper, WorkloadDemand> implements WorkloadDemandService {

    @Autowired
    private WorkloadReminderService workloadReminderService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> importExcel(MultipartFile file) {
        log.info("开始导入工作量核定需求Excel，文件名：{}，大小：{}字节", file.getOriginalFilename(), file.getSize());

        List<WorkloadDemand> successList = new ArrayList<>();
        List<Map<String, Object>> failDetails = new ArrayList<>();
        final int[] totalRows = {0};

        try {
            EasyExcel.read(file.getInputStream(), WorkloadDemandExcelDTO.class, new ReadListener<WorkloadDemandExcelDTO>() {
                @Override
                public void invoke(WorkloadDemandExcelDTO dto, AnalysisContext context) {
                    totalRows[0]++;
                    int rowIndex = context.readRowHolder().getRowIndex() + 1; // Excel行号从1开始

                    // 逐行校验
                    String errorMsg = validateRow(dto);
                    if (errorMsg != null) {
                        Map<String, Object> fail = new HashMap<>();
                        fail.put("rowIndex", rowIndex);
                        fail.put("demandName", dto.getDemandName());
                        fail.put("reason", errorMsg);
                        failDetails.add(fail);
                        log.warn("第{}行校验失败：{}", rowIndex, errorMsg);
                        return;
                    }

                    // 转换为实体
                    WorkloadDemand demand = new WorkloadDemand();
                    demand.setDemandName(dto.getDemandName().trim());
                    demand.setDemandDesc(StringUtils.hasText(dto.getDemandDesc()) ? dto.getDemandDesc().trim() : null);
                    demand.setProductManager(dto.getProductManager().trim());
                    demand.setSystemName(dto.getSystemName().trim());
                    demand.setInitialWorkload(new BigDecimal(dto.getInitialWorkload().trim()));
                    demand.setInitialAmount(new BigDecimal(dto.getInitialAmount().trim()));
                    demand.setStatus(WorkloadStatus.PENDING);
                    demand.setCreateTime(LocalDateTime.now());
                    demand.setUpdateTime(LocalDateTime.now());

                    successList.add(demand);
                }

                @Override
                public void doAfterAllAnalysed(AnalysisContext context) {
                    log.info("Excel解析完成，共{}行，成功{}行，失败{}行", totalRows[0], successList.size(), failDetails.size());
                }
            }).sheet().doRead();

        } catch (IOException e) {
            log.error("读取Excel文件失败", e);
            throw new RuntimeException("读取Excel文件失败", e);
        }

        // 按文档要求：存在任何失败行时，全部回滚，0条入库
        if (!failDetails.isEmpty()) {
            log.warn("导入存在{}行校验失败，全部数据回滚，0条入库", failDetails.size());
            Map<String, Object> result = new HashMap<>();
            result.put("totalRows", totalRows[0]);
            result.put("successCount", 0);
            result.put("failCount", failDetails.size());
            result.put("failDetails", failDetails);
            // 抛出异常触发事务回滚（即使尚未写入，也确保一致性）
            throw new BusinessException(400, "导入完成，部分数据校验失败，已回滚全部数据", result);
        }

        // 全部校验通过，批量保存
        if (!successList.isEmpty()) {
            this.saveBatch(successList);
            log.info("批量保存成功，共{}条记录", successList.size());

            // 模拟通知产品经理
            for (WorkloadDemand demand : successList) {
                logNotification(demand);
            }
        }

        // 构建返回结果
        Map<String, Object> result = new HashMap<>();
        result.put("totalRows", totalRows[0]);
        result.put("successCount", successList.size());
        result.put("failCount", 0);
        result.put("failDetails", new ArrayList<>());

        log.info("导入完成，总行数：{}，成功：{}，失败：{}", totalRows[0], successList.size(), failDetails.size());
        return result;
    }

    /**
     * 校验单行数据
     *
     * @return 错误信息，null 表示校验通过
     */
    private String validateRow(WorkloadDemandExcelDTO dto) {
        if (!StringUtils.hasText(dto.getDemandName())) {
            return "需求名称为空";
        }
        if (!StringUtils.hasText(dto.getProductManager())) {
            return "产品经理为空";
        }
        if (!StringUtils.hasText(dto.getSystemName())) {
            return "归属系统为空";
        }
        if (!StringUtils.hasText(dto.getInitialWorkload())) {
            return "初核工作量为空";
        }
        try {
            BigDecimal workload = new BigDecimal(dto.getInitialWorkload().trim());
            if (workload.compareTo(BigDecimal.ZERO) <= 0) {
                return "初核工作量必须大于 0";
            }
        } catch (NumberFormatException e) {
            return "初核工作量格式不正确";
        }
        if (!StringUtils.hasText(dto.getInitialAmount())) {
            return "初核金额为空";
        }
        try {
            BigDecimal amount = new BigDecimal(dto.getInitialAmount().trim());
            if (amount.compareTo(BigDecimal.ZERO) < 0) {
                return "初核金额不能为负数";
            }
        } catch (NumberFormatException e) {
            return "初核金额格式不正确";
        }
        return null;
    }

    /**
     * 模拟通知产品经理（日志方式）
     */
    private void logNotification(WorkloadDemand demand) {
        log.info("【工作量核定通知】产品经理={}, 需求名称={}, 状态={}, 通知时间={}",
                demand.getProductManager(),
                demand.getDemandName(),
                demand.getStatus(),
                LocalDateTime.now());
    }

    @Override
    public void downloadTemplate(HttpServletResponse response) {
        log.info("开始下载工作量核定需求导入模板（含示例数据）");
        try {
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setCharacterEncoding("utf-8");
            String fileName = URLEncoder.encode("工作量核定需求导入模板", "UTF-8").replaceAll("\\+", "%20");
            response.setHeader("Content-disposition", "attachment;filename*=utf-8''" + fileName + ".xlsx");

            // 创建示例数据
            List<WorkloadDemandExcelDTO> list = new ArrayList<>();
            WorkloadDemandExcelDTO example = new WorkloadDemandExcelDTO();
            example.setDemandName("一线体验官工单流转优化");
            example.setDemandDesc("优化工单状态流转逻辑，支持批量审批");
            example.setProductManager("张三");
            example.setSystemName("yxtyg 体验官系统");
            example.setInitialWorkload("5.50");
            example.setInitialAmount("8250.00");
            list.add(example);

            EasyExcel.write(response.getOutputStream(), WorkloadDemandExcelDTO.class)
                    .sheet("导入模板")
                    .doWrite(list);

            log.info("下载模板成功");
        } catch (IOException e) {
            log.error("下载模板失败", e);
            throw new RuntimeException("下载模板失败", e);
        }
    }

    @Override
    public void exportEmptyTemplate(HttpServletResponse response) {
        log.info("开始下载空模板（仅表头）");
        try {
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setCharacterEncoding("utf-8");
            String fileName = URLEncoder.encode("工作量核定需求导入模板", "UTF-8").replaceAll("\\+", "%20");
            response.setHeader("Content-disposition", "attachment;filename*=utf-8''" + fileName + ".xlsx");

            EasyExcel.write(response.getOutputStream(), WorkloadDemandExcelDTO.class)
                    .sheet("导入模板")
                    .doWrite(new ArrayList<>());

            log.info("下载空模板成功");
        } catch (IOException e) {
            log.error("下载空模板失败", e);
            throw new RuntimeException("下载空模板失败", e);
        }
    }

    @Override
    public PageResult<WorkloadDemand> queryPage(WorkloadDemandQueryDTO queryDTO) {
        log.debug("查询工作量核定需求列表，条件：{}", queryDTO);

        LambdaQueryWrapper<WorkloadDemand> wrapper = new LambdaQueryWrapper<>();

        if (StringUtils.hasText(queryDTO.getStatus())) {
            wrapper.eq(WorkloadDemand::getStatus, queryDTO.getStatus());
        }
        if (StringUtils.hasText(queryDTO.getProductManager())) {
            wrapper.eq(WorkloadDemand::getProductManager, queryDTO.getProductManager());
        }
        if (StringUtils.hasText(queryDTO.getSystemName())) {
            wrapper.eq(WorkloadDemand::getSystemName, queryDTO.getSystemName());
        }
        if (StringUtils.hasText(queryDTO.getKeyword())) {
            wrapper.like(WorkloadDemand::getDemandName, queryDTO.getKeyword());
        }

        // 数据权限：产品经理仅可见本人负责的需求
        if (UserContext.isProductManager()) {
            wrapper.eq(WorkloadDemand::getProductManager, UserContext.getUsername());
        }

        wrapper.orderByDesc(WorkloadDemand::getCreateTime);

        Page<WorkloadDemand> page = new Page<>(queryDTO.getCurrent(), queryDTO.getSize());
        Page<WorkloadDemand> result = this.page(page, wrapper);

        log.info("查询工作量核定需求列表完成，共{}条记录", result.getTotal());
        return PageResult.of(result);
    }

    @Override
    public Map<String, Object> getStatusStatistics() {
        log.debug("查询工作量核定需求状态统计");

        QueryWrapper<WorkloadDemand> wrapper = new QueryWrapper<>();

        // 数据权限：产品经理仅统计本人负责的需求
        if (UserContext.isProductManager()) {
            wrapper.eq("product_manager", UserContext.getUsername());
        }

        wrapper.select("status, count(*) as cnt").groupBy("status");
        List<Map<String, Object>> stats = this.baseMapper.selectMaps(wrapper);

        long pending = 0, filled = 0, confirmed = 0;
        for (Map<String, Object> row : stats) {
            String status = (String) row.get("status");
            long count = ((Number) row.get("cnt")).longValue();
            if (WorkloadStatus.PENDING.equals(status)) {
                pending = count;
            } else if (WorkloadStatus.FILLED.equals(status)) {
                filled = count;
            } else if (WorkloadStatus.CONFIRMED.equals(status)) {
                confirmed = count;
            }
        }

        long total = pending + filled + confirmed;

        Map<String, Object> result = new HashMap<>();
        result.put("pending", pending);
        result.put("filled", filled);
        result.put("confirmed", confirmed);
        result.put("total", total);

        log.info("状态统计：待填写={}, 已填写={}, 已核定={}, 总计={}", pending, filled, confirmed, total);
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public WorkloadReminder remind(Long id) {
        log.info("发起催办，需求ID：{}", id);

        WorkloadDemand demand = this.getById(id);
        if (demand == null) {
            throw new BusinessException(400, "需求不存在");
        }
        if (!WorkloadStatus.PENDING.equals(demand.getStatus())) {
            throw new BusinessException(400, "催办失败：仅待填写状态的需求可发起催办");
        }

        WorkloadReminder reminder = new WorkloadReminder();
        reminder.setDemandId(id);
        reminder.setProductManager(demand.getProductManager());
        reminder.setOperator(UserContext.getUsername());
        reminder.setReminderTime(LocalDateTime.now());

        workloadReminderService.save(reminder);
        log.info("催办成功，需求ID：{}，产品经理：{}，催办人：{}", id, demand.getProductManager(), UserContext.getUsername());

        return reminder;
    }

    @Override
    public List<WorkloadReminder> listReminders(Long demandId) {
        log.debug("查询需求{}的催办记录", demandId);
        return workloadReminderService.listByDemandId(demandId);
    }

    @Override
    public PageResult<WorkloadDemand> queryPendingList(WorkloadDemandQueryDTO queryDTO) {
        log.debug("查询待填写需求列表，当前用户：{}，分页：{}页，{}条", UserContext.getUsername(), queryDTO.getCurrent(), queryDTO.getSize());

        LambdaQueryWrapper<WorkloadDemand> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(WorkloadDemand::getStatus, WorkloadStatus.PENDING);
        // 产品经理仅可见本人负责的需求
        wrapper.eq(WorkloadDemand::getProductManager, UserContext.getUsername());
        wrapper.orderByDesc(WorkloadDemand::getCreateTime);

        Page<WorkloadDemand> page = new Page<>(queryDTO.getCurrent(), queryDTO.getSize());
        Page<WorkloadDemand> result = this.page(page, wrapper);

        log.info("查询待填写需求列表完成，共{}条记录", result.getTotal());
        return PageResult.of(result);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public WorkloadDemand fillFinalWorkload(Long id, BigDecimal finalWorkload) {
        log.info("提交最终核定工作量，需求ID：{}，最终工作量：{}，操作人：{}", id, finalWorkload, UserContext.getUsername());

        // 1. 校验最终工作量
        if (finalWorkload == null) {
            throw new BusinessException(400, "最终核定工作量必填");
        }
        if (finalWorkload.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException(400, "最终核定工作量必须大于 0");
        }

        // 2. 查询需求并校验权限和状态
        WorkloadDemand demand = this.getById(id);
        if (demand == null) {
            throw new BusinessException(400, "需求不存在");
        }
        if (!UserContext.getUsername().equals(demand.getProductManager())) {
            throw new BusinessException(403, "您无权操作该需求");
        }
        if (!WorkloadStatus.PENDING.equals(demand.getStatus())) {
            throw new BusinessException(400, "该需求已填写/已核定，不允许重复提交");
        }

        // 3. 计算核减工作量（先将 finalWorkload 保留两位小数，再计算）
        if (demand.getInitialWorkload() == null) {
            throw new BusinessException(400, "初核工作量数据异常，无法计算核减工作量");
        }
        BigDecimal finalWorkloadScaled = finalWorkload.setScale(2, java.math.RoundingMode.HALF_UP);
        BigDecimal reducedWorkload = demand.getInitialWorkload().subtract(finalWorkloadScaled)
                .setScale(2, java.math.RoundingMode.HALF_UP);

        // 4. 更新字段（使用条件更新实现乐观锁效果）
        LambdaQueryWrapper<WorkloadDemand> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(WorkloadDemand::getId, id);
        wrapper.eq(WorkloadDemand::getStatus, WorkloadStatus.PENDING);

        WorkloadDemand update = new WorkloadDemand();
        update.setFinalWorkload(finalWorkloadScaled);
        update.setReducedWorkload(reducedWorkload);
        update.setStatus(WorkloadStatus.FILLED);
        update.setUpdateTime(LocalDateTime.now());

        boolean updated = this.update(update, wrapper);
        if (!updated) {
            throw new BusinessException(400, "该需求状态已变更，请刷新页面后重试");
        }

        // 5. 返回更新后的数据
        WorkloadDemand result = this.getById(id);
        log.info("提交最终核定工作量成功，需求ID：{}，finalWorkload：{}，reducedWorkload：{}，status：{}",
                id, finalWorkloadScaled, reducedWorkload, WorkloadStatus.FILLED);
        return result;
    }

    @Override
    public void exportReport(WorkloadDemandQueryDTO queryDTO, HttpServletResponse response) {
        log.info("导出核算结果报表，条件：{}，操作人：{}", queryDTO, UserContext.getUsername());

        try {
            // 1. 构建查询条件
            LambdaQueryWrapper<WorkloadDemand> wrapper = new LambdaQueryWrapper<>();
            if (StringUtils.hasText(queryDTO.getStatus())) {
                wrapper.eq(WorkloadDemand::getStatus, queryDTO.getStatus());
            }
            if (StringUtils.hasText(queryDTO.getProductManager())) {
                wrapper.eq(WorkloadDemand::getProductManager, queryDTO.getProductManager());
            }
            if (StringUtils.hasText(queryDTO.getSystemName())) {
                wrapper.eq(WorkloadDemand::getSystemName, queryDTO.getSystemName());
            }
            if (StringUtils.hasText(queryDTO.getKeyword())) {
                wrapper.like(WorkloadDemand::getDemandName, queryDTO.getKeyword());
            }
            // 数据权限：产品经理仅导出本人数据
            if (UserContext.isProductManager()) {
                wrapper.eq(WorkloadDemand::getProductManager, UserContext.getUsername());
            }
            wrapper.orderByDesc(WorkloadDemand::getCreateTime);

            // 2. 查询数据（限制 50000 条）
            Page<WorkloadDemand> page = new Page<>(1, 50000);
            Page<WorkloadDemand> result = this.page(page, wrapper);
            List<WorkloadDemand> records = result.getRecords();

            // 3. 转换导出数据
            List<com.jscm.yxtyg.dto.WorkloadExportDTO> exportList = new ArrayList<>();
            for (WorkloadDemand d : records) {
                com.jscm.yxtyg.dto.WorkloadExportDTO dto = new com.jscm.yxtyg.dto.WorkloadExportDTO();
                dto.setDemandName(d.getDemandName());
                dto.setProductManager(d.getProductManager());
                dto.setSystemName(d.getSystemName());
                dto.setInitialWorkload(d.getInitialWorkload());
                dto.setFinalWorkload(d.getFinalWorkload());
                dto.setReducedWorkload(d.getReducedWorkload());
                dto.setStatus(d.getStatus());
                exportList.add(dto);
            }

            // 4. 设置响应头
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setCharacterEncoding("utf-8");
            String dateTime = java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")
                    .format(java.time.LocalDateTime.now());
            String fileName = URLEncoder.encode("工作量核算报表_" + dateTime, "UTF-8").replaceAll("\\+", "%20");
            response.setHeader("Content-disposition", "attachment;filename*=utf-8''" + fileName + ".xlsx");

            // 5. 超限提示
            long totalCount = result.getTotal();
            if (totalCount > 50000) {
                log.warn("导出数据量超过50000条限制，实际{}条，仅导出前50000条", totalCount);
                response.setHeader("X-Export-Limit-Notice", "数据量超过50000条，仅导出前50000条");
            }

            // 6. 写入 Excel
            EasyExcel.write(response.getOutputStream(), com.jscm.yxtyg.dto.WorkloadExportDTO.class)
                    .sheet("核算报表")
                    .doWrite(exportList);

            log.info("导出核算结果报表成功，共{}条记录", exportList.size());
        } catch (IOException e) {
            log.error("导出核算结果报表失败", e);
            throw new RuntimeException("导出报表失败", e);
        }
    }

    @Override
    public List<String> listAllProductManagers() {
        log.debug("查询所有产品经理列表");
        QueryWrapper<WorkloadDemand> wrapper = new QueryWrapper<>();
        wrapper.select("DISTINCT product_manager").orderByAsc("product_manager");
        List<Map<String, Object>> maps = this.baseMapper.selectMaps(wrapper);
        return maps.stream()
                .map(m -> (String) m.get("product_manager"))
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toList());
    }

    @Override
    public List<String> listAllSystemNames() {
        log.debug("查询所有归属系统列表");
        QueryWrapper<WorkloadDemand> wrapper = new QueryWrapper<>();
        wrapper.select("DISTINCT system_name").orderByAsc("system_name");
        List<Map<String, Object>> maps = this.baseMapper.selectMaps(wrapper);
        return maps.stream()
                .map(m -> (String) m.get("system_name"))
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toList());
    }
}
