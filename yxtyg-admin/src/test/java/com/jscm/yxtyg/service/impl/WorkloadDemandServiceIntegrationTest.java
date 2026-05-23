package com.jscm.yxtyg.service.impl;

import com.alibaba.excel.EasyExcel;
import com.jscm.yxtyg.common.PageResult;
import com.jscm.yxtyg.config.UserContext;
import com.jscm.yxtyg.dto.WorkloadDemandExcelDTO;
import com.jscm.yxtyg.dto.WorkloadDemandQueryDTO;
import com.jscm.yxtyg.entity.WorkloadDemand;
import com.jscm.yxtyg.entity.WorkloadReminder;
import com.jscm.yxtyg.exception.BusinessException;
import com.jscm.yxtyg.service.WorkloadDemandService;
import com.jscm.yxtyg.service.WorkloadReminderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.annotation.Rollback;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.jdbc.SqlConfig;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 工作量核定需求服务集成测试
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Transactional
@Rollback
@Sql(scripts = "/sql/init-workload-demand.sql", executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, config = @SqlConfig(encoding = "UTF-8"))
@DisplayName("工作量核定需求服务集成测试")
class WorkloadDemandServiceIntegrationTest {

    @Autowired
    private WorkloadDemandService workloadDemandService;

    @Autowired
    private WorkloadReminderService workloadReminderService;

    @BeforeEach
    void setUp() {
        UserContext.clear();
    }

    @Test
    @DisplayName("导入-全部成功")
    void importExcel_allSuccess() throws Exception {
        // 构建测试数据
        List<WorkloadDemandExcelDTO> list = new ArrayList<>();
        WorkloadDemandExcelDTO dto1 = new WorkloadDemandExcelDTO();
        dto1.setDemandName("需求A");
        dto1.setDemandDesc("描述A");
        dto1.setProductManager("张三");
        dto1.setSystemName("系统A");
        dto1.setInitialWorkload("5.50");
        dto1.setInitialAmount("1000.00");
        list.add(dto1);

        WorkloadDemandExcelDTO dto2 = new WorkloadDemandExcelDTO();
        dto2.setDemandName("需求B");
        dto2.setProductManager("李四");
        dto2.setSystemName("系统B");
        dto2.setInitialWorkload("3.00");
        dto2.setInitialAmount("500.00");
        list.add(dto2);

        // 生成 Excel 字节数组
        byte[] excelBytes = generateExcelBytes(list);
        MockMultipartFile file = new MockMultipartFile(
                "file", "test.xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                excelBytes
        );

        Map<String, Object> result = workloadDemandService.importExcel(file);

        assertNotNull(result);
        assertEquals(2, result.get("successCount"));
        assertEquals(0, result.get("failCount"));
        assertEquals(2, result.get("totalRows"));

        // 验证数据库数据
        List<WorkloadDemand> demands = workloadDemandService.list();
        assertTrue(demands.size() >= 2);
    }

    @Test
    @DisplayName("导入-部分失败（校验失败，全部回滚）")
    void importExcel_partialFail() throws Exception {
        List<WorkloadDemandExcelDTO> list = new ArrayList<>();
        // 合法数据
        WorkloadDemandExcelDTO dto1 = new WorkloadDemandExcelDTO();
        dto1.setDemandName("合法需求");
        dto1.setProductManager("张三");
        dto1.setSystemName("系统A");
        dto1.setInitialWorkload("5.00");
        dto1.setInitialAmount("1000.00");
        list.add(dto1);

        // 非法数据：需求名称为空
        WorkloadDemandExcelDTO dto2 = new WorkloadDemandExcelDTO();
        dto2.setDemandName("");
        dto2.setProductManager("李四");
        dto2.setSystemName("系统B");
        dto2.setInitialWorkload("3.00");
        dto2.setInitialAmount("500.00");
        list.add(dto2);

        // 非法数据：初核工作量 <= 0
        WorkloadDemandExcelDTO dto3 = new WorkloadDemandExcelDTO();
        dto3.setDemandName("非法工作量");
        dto3.setProductManager("王五");
        dto3.setSystemName("系统C");
        dto3.setInitialWorkload("0");
        dto3.setInitialAmount("100.00");
        list.add(dto3);

        byte[] excelBytes = generateExcelBytes(list);
        MockMultipartFile file = new MockMultipartFile(
                "file", "test.xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                excelBytes
        );

        BusinessException ex = assertThrows(BusinessException.class,
                () -> workloadDemandService.importExcel(file));

        assertEquals(400, ex.getCode());
        @SuppressWarnings("unchecked")
        Map<String, Object> result = (Map<String, Object>) ex.getData();
        assertNotNull(result);
        assertEquals(0, result.get("successCount")); // 全部回滚，0条入库
        assertEquals(2, result.get("failCount"));
        assertEquals(3, result.get("totalRows"));

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> failDetails = (List<Map<String, Object>>) result.get("failDetails");
        assertEquals(2, failDetails.size());
    }

    @Test
    @DisplayName("导入-全部失败")
    void importExcel_allFail() throws Exception {
        List<WorkloadDemandExcelDTO> list = new ArrayList<>();
        // 需求名称为空
        WorkloadDemandExcelDTO dto1 = new WorkloadDemandExcelDTO();
        dto1.setDemandName("  ");
        dto1.setProductManager("张三");
        dto1.setSystemName("系统A");
        dto1.setInitialWorkload("5.00");
        dto1.setInitialAmount("1000.00");
        list.add(dto1);

        // 初核工作量 <= 0
        WorkloadDemandExcelDTO dto2 = new WorkloadDemandExcelDTO();
        dto2.setDemandName("非法工作量");
        dto2.setProductManager("李四");
        dto2.setSystemName("系统B");
        dto2.setInitialWorkload("0");
        dto2.setInitialAmount("500.00");
        list.add(dto2);

        byte[] excelBytes = generateExcelBytes(list);
        MockMultipartFile file = new MockMultipartFile(
                "file", "test.xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                excelBytes
        );

        BusinessException ex = assertThrows(BusinessException.class,
                () -> workloadDemandService.importExcel(file));

        assertEquals(400, ex.getCode());
        @SuppressWarnings("unchecked")
        Map<String, Object> result = (Map<String, Object>) ex.getData();
        assertNotNull(result);
        assertEquals(0, result.get("successCount"));
        assertEquals(2, result.get("failCount"));
    }

    // ==================== Story 08：需求看板与催办 ====================

    @Test
    @DisplayName("分页查询-默认条件")
    void queryPage_default() {
        WorkloadDemandQueryDTO queryDTO = new WorkloadDemandQueryDTO();
        queryDTO.setCurrent(1L);
        queryDTO.setSize(10L);

        PageResult<WorkloadDemand> result = workloadDemandService.queryPage(queryDTO);

        assertNotNull(result);
        assertEquals(5, result.getTotal().intValue());
        assertEquals(5, result.getRecords().size());
    }

    @Test
    @DisplayName("分页查询-按状态筛选（待填写）")
    void queryPage_filterByStatus() {
        WorkloadDemandQueryDTO queryDTO = new WorkloadDemandQueryDTO();
        queryDTO.setCurrent(1L);
        queryDTO.setSize(10L);
        queryDTO.setStatus("待填写");

        PageResult<WorkloadDemand> result = workloadDemandService.queryPage(queryDTO);

        assertNotNull(result);
        assertTrue(result.getTotal() >= 0);
        result.getRecords().forEach(d ->
            assertEquals("待填写", d.getStatus())
        );
    }

    @Test
    @DisplayName("分页查询-按关键词筛选")
    void queryPage_filterByKeyword() {
        WorkloadDemandQueryDTO queryDTO = new WorkloadDemandQueryDTO();
        queryDTO.setCurrent(1L);
        queryDTO.setSize(10L);
        queryDTO.setKeyword("AI");

        PageResult<WorkloadDemand> result = workloadDemandService.queryPage(queryDTO);

        assertNotNull(result);
        assertTrue(result.getRecords().size() >= 1);
        result.getRecords().forEach(d ->
            assertTrue(d.getDemandName().contains("AI"))
        );
    }

    @Test
    @DisplayName("分页查询-按产品经理筛选")
    void queryPage_filterByProductManager() {
        WorkloadDemandQueryDTO queryDTO = new WorkloadDemandQueryDTO();
        queryDTO.setCurrent(1L);
        queryDTO.setSize(10L);
        queryDTO.setProductManager("张三");

        PageResult<WorkloadDemand> result = workloadDemandService.queryPage(queryDTO);

        assertNotNull(result);
        result.getRecords().forEach(d ->
            assertEquals("张三", d.getProductManager())
        );
    }

    @Test
    @DisplayName("状态统计-全部")
    void getStatusStatistics() {
        Map<String, Object> result = workloadDemandService.getStatusStatistics();

        assertNotNull(result);
        assertEquals(3, ((Number) result.get("pending")).intValue());
        assertEquals(1, ((Number) result.get("filled")).intValue());
        assertEquals(1, ((Number) result.get("confirmed")).intValue());
        assertEquals(5, ((Number) result.get("total")).intValue());
    }

    @Test
    @DisplayName("催办-成功")
    void remind_success() {
        UserContext.set("admin", "sys_admin");

        WorkloadReminder reminder = workloadDemandService.remind(1L);

        assertNotNull(reminder);
        assertEquals(1L, reminder.getDemandId());
        assertEquals("张三", reminder.getProductManager());
        assertEquals("admin", reminder.getOperator());
        assertNotNull(reminder.getReminderTime());
    }

    @Test
    @DisplayName("催办-失败：需求不存在")
    void remind_fail_notFound() {
        UserContext.set("admin", "sys_admin");

        BusinessException ex = assertThrows(BusinessException.class,
                () -> workloadDemandService.remind(99999L));

        assertEquals("需求不存在", ex.getMessage());
    }

    @Test
    @DisplayName("催办-失败：非待填写状态")
    void remind_fail_notPending() {
        UserContext.set("admin", "sys_admin");

        // id=3 的状态是"已核定"
        BusinessException ex = assertThrows(BusinessException.class,
                () -> workloadDemandService.remind(3L));

        assertEquals("催办失败：仅待填写状态的需求可发起催办", ex.getMessage());
    }

    @Test
    @DisplayName("查询催办记录")
    void listReminders() {
        UserContext.set("admin", "sys_admin");
        workloadDemandService.remind(1L);
        workloadDemandService.remind(1L);

        List<WorkloadReminder> list = workloadDemandService.listReminders(1L);

        assertNotNull(list);
        assertEquals(2, list.size());
        list.forEach(r -> {
            assertEquals(1L, r.getDemandId());
            assertEquals("张三", r.getProductManager());
        });
    }

    @Test
    @DisplayName("分页查询-产品经理数据权限")
    void queryPage_dataPermission() {
        UserContext.set("张三", "product_manager");

        WorkloadDemandQueryDTO queryDTO = new WorkloadDemandQueryDTO();
        queryDTO.setCurrent(1L);
        queryDTO.setSize(10L);

        PageResult<WorkloadDemand> result = workloadDemandService.queryPage(queryDTO);

        assertNotNull(result);
        result.getRecords().forEach(d ->
            assertEquals("张三", d.getProductManager())
        );
    }

    @Test
    @DisplayName("状态统计-产品经理数据权限")
    void getStatusStatistics_dataPermission() {
        UserContext.set("张三", "product_manager");

        Map<String, Object> result = workloadDemandService.getStatusStatistics();

        assertNotNull(result);
        // 张三有2条记录：1条待填写 + 1条已填写
        assertEquals(1, ((Number) result.get("pending")).intValue());
        assertEquals(1, ((Number) result.get("filled")).intValue());
        assertEquals(0, ((Number) result.get("confirmed")).intValue());
        assertEquals(2, ((Number) result.get("total")).intValue());
    }

    // ==================== Story 09：最终核定工作量填写 ====================

    @Test
    @DisplayName("待填写列表-正常查询")
    void queryPendingList_normal() {
        UserContext.set("张三", "product_manager");

        WorkloadDemandQueryDTO queryDTO = new WorkloadDemandQueryDTO();
        queryDTO.setCurrent(1L);
        queryDTO.setSize(10L);

        PageResult<WorkloadDemand> result = workloadDemandService.queryPendingList(queryDTO);

        assertNotNull(result);
        assertEquals(1, result.getRecords().size()); // 张三只有1条待填写
        assertEquals("张三", result.getRecords().get(0).getProductManager());
        assertEquals("待填写", result.getRecords().get(0).getStatus());
    }

    @Test
    @DisplayName("待填写列表-无数据")
    void queryPendingList_empty() {
        UserContext.set("不存在的产品经理", "product_manager");

        WorkloadDemandQueryDTO queryDTO = new WorkloadDemandQueryDTO();
        queryDTO.setCurrent(1L);
        queryDTO.setSize(10L);

        PageResult<WorkloadDemand> result = workloadDemandService.queryPendingList(queryDTO);

        assertNotNull(result);
        assertEquals(0, result.getRecords().size());
        assertEquals(0L, result.getTotal());
    }

    @Test
    @DisplayName("填写最终工作量-正常")
    void fillFinalWorkload_success() {
        UserContext.set("张三", "product_manager");

        WorkloadDemand result = workloadDemandService.fillFinalWorkload(1L, new BigDecimal("10.00"));

        assertNotNull(result);
        assertEquals(new BigDecimal("10.00"), result.getFinalWorkload());
        assertEquals(new BigDecimal("5.00"), result.getReducedWorkload()); // 15 - 10 = 5
        assertEquals("已填写", result.getStatus());
    }

    @Test
    @DisplayName("填写最终工作量-等于初核工作量")
    void fillFinalWorkload_equalToInitial() {
        UserContext.set("张三", "product_manager");

        WorkloadDemand result = workloadDemandService.fillFinalWorkload(1L, new BigDecimal("15.00"));

        assertNotNull(result);
        assertEquals(new BigDecimal("15.00"), result.getFinalWorkload());
        assertEquals(new BigDecimal("0.00"), result.getReducedWorkload());
        assertEquals("已填写", result.getStatus());
    }

    @Test
    @DisplayName("填写最终工作量-大于初核工作量")
    void fillFinalWorkload_greaterThanInitial() {
        UserContext.set("张三", "product_manager");

        WorkloadDemand result = workloadDemandService.fillFinalWorkload(1L, new BigDecimal("20.00"));

        assertNotNull(result);
        assertEquals(new BigDecimal("20.00"), result.getFinalWorkload());
        assertEquals(new BigDecimal("-5.00"), result.getReducedWorkload()); // 15 - 20 = -5
        assertEquals("已填写", result.getStatus());
    }

    @Test
    @DisplayName("填写最终工作量-失败：已填写状态重复提交")
    void fillFinalWorkload_fail_alreadyFilled() {
        UserContext.set("张三", "product_manager");

        BusinessException ex = assertThrows(BusinessException.class,
                () -> workloadDemandService.fillFinalWorkload(2L, new BigDecimal("8.00")));

        assertEquals("该需求已填写/已核定，不允许重复提交", ex.getMessage());
    }

    @Test
    @DisplayName("填写最终工作量-失败：已核定状态重复提交")
    void fillFinalWorkload_fail_alreadyConfirmed() {
        UserContext.set("李四", "product_manager");

        BusinessException ex = assertThrows(BusinessException.class,
                () -> workloadDemandService.fillFinalWorkload(3L, new BigDecimal("5.00")));

        assertEquals("该需求已填写/已核定，不允许重复提交", ex.getMessage());
    }

    @Test
    @DisplayName("填写最终工作量-失败：越权操作")
    void fillFinalWorkload_fail_noPermission() {
        UserContext.set("李四", "product_manager");

        // id=1 属于张三
        BusinessException ex = assertThrows(BusinessException.class,
                () -> workloadDemandService.fillFinalWorkload(1L, new BigDecimal("8.00")));

        assertEquals("您无权操作该需求", ex.getMessage());
    }

    @Test
    @DisplayName("填写最终工作量-失败：finalWorkload 为 null")
    void fillFinalWorkload_fail_null() {
        UserContext.set("张三", "product_manager");

        BusinessException ex = assertThrows(BusinessException.class,
                () -> workloadDemandService.fillFinalWorkload(1L, null));

        assertEquals("最终核定工作量必填", ex.getMessage());
    }

    @Test
    @DisplayName("填写最终工作量-失败：finalWorkload 为 0")
    void fillFinalWorkload_fail_zero() {
        UserContext.set("张三", "product_manager");

        BusinessException ex = assertThrows(BusinessException.class,
                () -> workloadDemandService.fillFinalWorkload(1L, BigDecimal.ZERO));

        assertEquals("最终核定工作量必须大于 0", ex.getMessage());
    }

    @Test
    @DisplayName("填写最终工作量-失败：finalWorkload 为负数")
    void fillFinalWorkload_fail_negative() {
        UserContext.set("张三", "product_manager");

        BusinessException ex = assertThrows(BusinessException.class,
                () -> workloadDemandService.fillFinalWorkload(1L, new BigDecimal("-1.00")));

        assertEquals("最终核定工作量必须大于 0", ex.getMessage());
    }

    // ==================== Story 10：核减工作量核算与报表 ====================

    @Test
    @DisplayName("列表查询-包含核减工作量字段")
    void queryPage_containsReducedWorkload() {
        UserContext.set("admin", "sys_admin");

        WorkloadDemandQueryDTO queryDTO = new WorkloadDemandQueryDTO();
        queryDTO.setCurrent(1L);
        queryDTO.setSize(10L);

        PageResult<WorkloadDemand> result = workloadDemandService.queryPage(queryDTO);

        assertNotNull(result);
        // 验证已填写的数据包含 reduced_workload
        result.getRecords().stream()
                .filter(d -> "已填写".equals(d.getStatus()))
                .forEach(d -> {
                    assertNotNull(d.getFinalWorkload());
                    assertNotNull(d.getReducedWorkload());
                });
    }

    @Test
    @DisplayName("核减工作量计算-高精度保留两位小数")
    void fillFinalWorkload_precision() {
        UserContext.set("张三", "product_manager");

        WorkloadDemand result = workloadDemandService.fillFinalWorkload(1L, new BigDecimal("12.345"));

        assertNotNull(result);
        assertEquals(new BigDecimal("12.35"), result.getFinalWorkload());
        assertEquals(new BigDecimal("2.65"), result.getReducedWorkload()); // 15.00 - 12.35 = 2.65
    }

    // ==================== 辅助方法 ====================

    private byte[] generateExcelBytes(List<WorkloadDemandExcelDTO> list) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        EasyExcel.write(out, WorkloadDemandExcelDTO.class).sheet("导入数据").doWrite(list);
        return out.toByteArray();
    }
}
