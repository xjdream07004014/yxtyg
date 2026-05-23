package com.jscm.yxtyg.service.impl;

import com.jscm.yxtyg.common.PageResult;
import com.jscm.yxtyg.dto.WorkOrderQueryDTO;
import com.jscm.yxtyg.entity.SolutionHistory;
import com.jscm.yxtyg.entity.WorkOrder;
import com.jscm.yxtyg.service.SolutionHistoryService;
import com.jscm.yxtyg.service.WorkOrderService;
import com.jscm.yxtyg.vo.WorkOrderDetailVO;
import com.jscm.yxtyg.vo.WorkOrderListVO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.Rollback;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 工单服务集成测试
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Transactional
@Rollback
class WorkOrderServiceIntegrationTest {

    @Autowired
    private WorkOrderService workOrderService;

    @Autowired
    private SolutionHistoryService solutionHistoryService;

    private WorkOrder buildWorkOrder(String orderNo, String city, String status, String content, String initiatorName) {
        WorkOrder order = new WorkOrder();
        order.setOrderNo(orderNo);
        order.setCity(city);
        order.setStatus(status);
        order.setContent(content);
        order.setInitiatorName(initiatorName);
        order.setHandlerName("测试处理人");
        order.setHandleUnit("测试单位");
        order.setDeclarePhone("13800138000");
        order.setCreatedAt(LocalDateTime.now());
        order.setUpdatedAt(LocalDateTime.now());
        return order;
    }

    private SolutionHistory buildSolutionHistory(Long workOrderId, String orderNo, String handlerName, String opinionContent, int sortOrder) {
        SolutionHistory history = new SolutionHistory();
        history.setWorkOrderId(workOrderId);
        history.setOrderNo(orderNo);
        history.setHandlerName(handlerName);
        history.setOpinionContent(opinionContent);
        history.setSortOrder(sortOrder);
        history.setCreatedAt(LocalDateTime.now());
        return history;
    }

    @Test
    void queryPage_unconditional_returnsData() {
        workOrderService.save(buildWorkOrder("20261101001", "南京", "处理中", "网络连接问题", "张三"));
        workOrderService.save(buildWorkOrder("20261102001", "苏州", "已回复", "系统报错问题", "李四"));

        WorkOrderQueryDTO query = new WorkOrderQueryDTO();
        query.setCurrent(1);
        query.setSize(10);
        PageResult<WorkOrderListVO> result = workOrderService.queryPage(query);

        assertTrue(result.getTotal() >= 2);
    }

    @Test
    void queryPage_filterByOrderNo() {
        workOrderService.save(buildWorkOrder("20261201001", "南京", "处理中", "网络问题", "张三"));
        workOrderService.save(buildWorkOrder("20261202001", "苏州", "已回复", "系统问题", "李四"));

        WorkOrderQueryDTO query = new WorkOrderQueryDTO();
        query.setCurrent(1);
        query.setSize(10);
        query.setOrderNo("20261201");
        PageResult<WorkOrderListVO> result = workOrderService.queryPage(query);

        assertTrue(result.getTotal().equals(1L));
        assertEquals("20261201001", result.getRecords().get(0).getOrderNo());
    }

    @Test
    void queryPage_filterByCity() {
        workOrderService.save(buildWorkOrder("20261301001", "南京", "处理中", "网络问题", "张三"));
        workOrderService.save(buildWorkOrder("20261302001", "苏州", "已回复", "系统问题", "李四"));

        WorkOrderQueryDTO query = new WorkOrderQueryDTO();
        query.setCurrent(1);
        query.setSize(10);
        query.setCity("南京");
        PageResult<WorkOrderListVO> result = workOrderService.queryPage(query);

        assertTrue(result.getTotal().equals(1L));
        assertEquals("南京", result.getRecords().get(0).getCity());
    }

    @Test
    void queryPage_filterByMonth() {
        workOrderService.save(buildWorkOrder("20261401001", "南京", "处理中", "网络问题", "张三"));
        workOrderService.save(buildWorkOrder("20260401001", "南京", "处理中", "历史问题", "张三"));

        WorkOrderQueryDTO query = new WorkOrderQueryDTO();
        query.setCurrent(1);
        query.setSize(10);
        query.setMonth("202614");
        PageResult<WorkOrderListVO> result = workOrderService.queryPage(query);

        assertTrue(result.getTotal().equals(1L));
        assertEquals("20261401001", result.getRecords().get(0).getOrderNo());
    }

    @Test
    void queryPage_filterByKeyword() {
        workOrderService.save(buildWorkOrder("20261501001", "南京", "处理中", "网络连接不稳定", "张三"));
        workOrderService.save(buildWorkOrder("20261502001", "苏州", "已回复", "系统崩溃无法登录", "李四"));

        WorkOrderQueryDTO query = new WorkOrderQueryDTO();
        query.setCurrent(1);
        query.setSize(10);
        query.setKeyword("网络连接");
        PageResult<WorkOrderListVO> result = workOrderService.queryPage(query);

        assertTrue(result.getTotal().equals(1L));
        assertEquals("网络连接不稳定", result.getRecords().get(0).getContent());
    }

    @Test
    void getDetail_success_withSolutionHistory() {
        WorkOrder order = buildWorkOrder("20261601001", "南京", "已回复", "网络连接问题", "张三");
        workOrderService.save(order);

        // 添加解决方案历史
        solutionHistoryService.save(buildSolutionHistory(order.getId(), "20261601001", "张三", "重启路由器解决", 0));
        solutionHistoryService.save(buildSolutionHistory(order.getId(), "20261601001", "李四", "检查网线连接", 1));

        WorkOrderDetailVO detail = workOrderService.getDetail(order.getId());

        assertNotNull(detail);
        assertEquals("20261601001", detail.getOrderNo());
        assertEquals("网络连接问题", detail.getContent());
        assertEquals("南京", detail.getCity());
        assertNotNull(detail.getSolutionHistoryList());
        assertEquals(2, detail.getSolutionHistoryList().size());
    }

    @Test
    void getDetail_notExistReturnsNull() {
        WorkOrderDetailVO detail = workOrderService.getDetail(99999L);
        assertNull(detail);
    }

    @Test
    void deleteWorkOrder_success_cascadeDeletesHistory() {
        WorkOrder order = buildWorkOrder("20261701001", "南京", "已回复", "网络问题", "张三");
        workOrderService.save(order);
        solutionHistoryService.save(buildSolutionHistory(order.getId(), "20261701001", "张三", "解决方案", 0));

        // 确认历史存在
        assertFalse(solutionHistoryService.listByWorkOrderId(order.getId()).isEmpty());

        // 删除
        workOrderService.deleteWorkOrder(order.getId());

        // 工单不存在
        assertNull(workOrderService.getById(order.getId()));
        // 历史不存在
        assertTrue(solutionHistoryService.listByWorkOrderId(order.getId()).isEmpty());
    }

    @Test
    void batchDeleteWorkOrder_success() {
        WorkOrder order1 = buildWorkOrder("20261801001", "南京", "已回复", "网络问题", "张三");
        WorkOrder order2 = buildWorkOrder("20261802001", "苏州", "已回复", "系统问题", "李四");
        workOrderService.save(order1);
        workOrderService.save(order2);
        solutionHistoryService.save(buildSolutionHistory(order1.getId(), "20261801001", "张三", "方案1", 0));
        solutionHistoryService.save(buildSolutionHistory(order2.getId(), "20261802001", "李四", "方案2", 0));

        workOrderService.batchDeleteWorkOrder(Arrays.asList(order1.getId(), order2.getId()));

        assertNull(workOrderService.getById(order1.getId()));
        assertNull(workOrderService.getById(order2.getId()));
        assertTrue(solutionHistoryService.listByWorkOrderId(order1.getId()).isEmpty());
        assertTrue(solutionHistoryService.listByWorkOrderId(order2.getId()).isEmpty());
    }

    @Test
    void queryPage_sortingOrder() {
        // 插入状态不同的工单：关闭 → 已回复 → 处理中
        workOrderService.save(buildWorkOrder("20261903001", "南京", "关闭", "问题已关闭", "张三"));
        workOrderService.save(buildWorkOrder("20261902001", "苏州", "已回复", "问题已回复", "李四"));
        workOrderService.save(buildWorkOrder("20261901001", "无锡", "处理中", "问题处理中", "王五"));

        WorkOrderQueryDTO query = new WorkOrderQueryDTO();
        query.setCurrent(1);
        query.setSize(10);
        PageResult<WorkOrderListVO> result = workOrderService.queryPage(query);

        // 排序规则：处理中 > 已回复 > 关闭（按 status 优先级），同优先级按 order_no DESC
        List<WorkOrderListVO> records = result.getRecords();
        // 至少包含3条记录
        assertTrue(records.size() >= 3, "应返回至少3条记录");
        // 处理中应在最前
        assertEquals("处理中", records.get(0).getStatus());
        // 找到第一个"关闭"的位置，它应该在"已回复"之后
        int firstClosedIndex = -1;
        int firstRepliedIndex = -1;
        for (int i = 0; i < records.size(); i++) {
            if ("关闭".equals(records.get(i).getStatus()) && firstClosedIndex == -1) {
                firstClosedIndex = i;
            }
            if ("已回复".equals(records.get(i).getStatus()) && firstRepliedIndex == -1) {
                firstRepliedIndex = i;
            }
        }
        assertTrue(firstRepliedIndex > 0, "已回复应在处理中之后");
        assertTrue(firstClosedIndex > firstRepliedIndex, "关闭应在已回复之后");
    }
}
