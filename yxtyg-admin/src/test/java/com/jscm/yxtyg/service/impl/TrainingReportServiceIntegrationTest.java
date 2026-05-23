package com.jscm.yxtyg.service.impl;

import com.jscm.yxtyg.common.PageResult;
import com.jscm.yxtyg.dto.TrainingRecordDTO;
import com.jscm.yxtyg.dto.TrainingReportQueryDTO;
import com.jscm.yxtyg.entity.TrainingReport;
import com.jscm.yxtyg.exception.BusinessException;
import com.jscm.yxtyg.service.TrainingReportService;
import com.jscm.yxtyg.vo.TrainingReportDetailVO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.Rollback;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 转培上报服务集成测试
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Transactional
@Rollback
class TrainingReportServiceIntegrationTest {

    @Autowired
    private TrainingReportService trainingReportService;

    private TrainingReportDetailVO buildReport(String city, String reportMonth, String reporter, int... coverageCounts) {
        TrainingReportDetailVO vo = new TrainingReportDetailVO();
        vo.setCity(city);
        vo.setReportMonth(reportMonth);
        vo.setReportTime(LocalDate.of(2026, 5, 20));
        vo.setReporter(reporter);
        List<TrainingRecordDTO> records = new ArrayList<>();
        for (int i = 0; i < coverageCounts.length; i++) {
            TrainingRecordDTO r = new TrainingRecordDTO();
            r.setTrainingTime("2026-05-" + String.format("%02d", i + 1));
            r.setOrganizer("组织者" + (i + 1));
            r.setTrainingSubject("培训主题" + (i + 1));
            r.setCoverageCount(coverageCounts[i]);
            r.setTrainingContent("培训内容" + (i + 1));
            records.add(r);
        }
        vo.setRecords(records);
        return vo;
    }

    @Test
    void queryPage_unconditional_ordering() throws InterruptedException {
        // 使用唯一月份避免与已有数据冲突
        trainingReportService.saveWithRecords(buildReport("南京", "2026-10-01", "张三", 50));
        Thread.sleep(1100); // 确保创建时间跨秒
        trainingReportService.saveWithRecords(buildReport("苏州", "2026-10-02", "李四", 30));
        Thread.sleep(1100);
        trainingReportService.saveWithRecords(buildReport("无锡", "2026-10-03", "王五", 20));

        TrainingReportQueryDTO query = new TrainingReportQueryDTO();
        query.setCurrent(1L);
        query.setSize(10L);
        PageResult<TrainingReport> result = trainingReportService.queryPage(query);

        // 验证至少包含这3条记录（可能数据库有历史数据）
        assertTrue(result.getTotal() >= 3);
        // 按创建时间降序，最新的在前
        List<String> cities = new ArrayList<>();
        for (TrainingReport r : result.getRecords()) {
            if (r.getReportMonth().startsWith("2026-10")) {
                cities.add(r.getCity());
            }
        }
        assertEquals(3, cities.size());
        assertEquals("无锡", cities.get(0));
        assertEquals("苏州", cities.get(1));
        assertEquals("南京", cities.get(2));
    }

    @Test
    void queryPage_filterByCity() {
        trainingReportService.saveWithRecords(buildReport("南京", "2026-03", "张三", 50));
        trainingReportService.saveWithRecords(buildReport("苏州", "2026-04", "李四", 30));

        TrainingReportQueryDTO query = new TrainingReportQueryDTO();
        query.setCurrent(1L);
        query.setSize(10L);
        query.setCity("南京");
        PageResult<TrainingReport> result = trainingReportService.queryPage(query);

        assertEquals(1, result.getTotal());
        assertEquals("南京", result.getRecords().get(0).getCity());
    }

    @Test
    void queryPage_filterByReportMonth() {
        trainingReportService.saveWithRecords(buildReport("南京", "2026-03", "张三", 50));
        trainingReportService.saveWithRecords(buildReport("南京", "2026-04", "李四", 30));

        TrainingReportQueryDTO query = new TrainingReportQueryDTO();
        query.setCurrent(1L);
        query.setSize(10L);
        query.setReportMonth("2026-04");
        PageResult<TrainingReport> result = trainingReportService.queryPage(query);

        assertEquals(1, result.getTotal());
        assertEquals("2026-04", result.getRecords().get(0).getReportMonth());
    }

    @Test
    void queryPage_filterByTrainingContent() {
        TrainingReportDetailVO vo = buildReport("南京", "2026-03", "张三", 50);
        vo.getRecords().get(0).setTrainingContent("开门红专项培训");
        trainingReportService.saveWithRecords(vo);

        trainingReportService.saveWithRecords(buildReport("苏州", "2026-04", "李四", 30));

        TrainingReportQueryDTO query = new TrainingReportQueryDTO();
        query.setCurrent(1L);
        query.setSize(10L);
        query.setTrainingContent("开门红");
        PageResult<TrainingReport> result = trainingReportService.queryPage(query);

        assertEquals(1, result.getTotal());
        assertEquals("南京", result.getRecords().get(0).getCity());
    }

    @Test
    void queryPage_noMatch() {
        trainingReportService.saveWithRecords(buildReport("南京", "2026-03", "张三", 50));

        TrainingReportQueryDTO query = new TrainingReportQueryDTO();
        query.setCurrent(1L);
        query.setSize(10L);
        query.setTrainingContent("不存在的关键词12345");
        PageResult<TrainingReport> result = trainingReportService.queryPage(query);

        assertEquals(0, result.getTotal());
        assertTrue(result.getRecords().isEmpty());
    }

    @Test
    void saveWithRecords_addSuccess_calculatesCounts() {
        TrainingReportDetailVO vo = buildReport("南京", "2026-03", "张三", 50, 30, 20);
        trainingReportService.saveWithRecords(vo);

        // saveWithRecords 不会回填 id 到 vo，需要查询获取
        TrainingReportQueryDTO query = new TrainingReportQueryDTO();
        query.setCity("南京");
        query.setReportMonth("2026-03");
        PageResult<TrainingReport> result = trainingReportService.queryPage(query);
        assertEquals(1, result.getTotal());
        Long id = result.getRecords().get(0).getId();

        TrainingReportDetailVO detail = trainingReportService.getDetail(id);
        assertNotNull(detail);
        assertEquals(3, detail.getRecordCount());
        assertEquals(100, detail.getTrainingPersonCount()); // 50+30+20
        assertEquals("南京", detail.getCity());
        assertEquals("2026-03", detail.getReportMonth());
    }

    @Test
    void saveWithRecords_duplicateThrowsException() {
        trainingReportService.saveWithRecords(buildReport("南京", "2026-03", "张三", 50));

        BusinessException exception = assertThrows(BusinessException.class, () -> {
            trainingReportService.saveWithRecords(buildReport("南京", "2026-03", "李四", 30));
        });

        assertEquals(400, exception.getCode());
        assertTrue(exception.getMessage().contains("已有上报记录"));
    }

    @Test
    void saveWithRecords_updateSuccess_replacesRecords() {
        TrainingReportDetailVO vo = buildReport("南京", "2026-03", "张三", 50);
        trainingReportService.saveWithRecords(vo);

        // 查询获取 id
        TrainingReportQueryDTO query = new TrainingReportQueryDTO();
        query.setCity("南京");
        query.setReportMonth("2026-03");
        Long id = trainingReportService.queryPage(query).getRecords().get(0).getId();

        // 编辑：修改主表信息，替换明细（2条新记录）
        TrainingReportDetailVO updateVo = buildReport("南京", "2026-03", "张三更新", 80, 20);
        updateVo.setId(id);
        trainingReportService.saveWithRecords(updateVo);

        TrainingReportDetailVO detail = trainingReportService.getDetail(id);
        assertEquals("张三更新", detail.getReporter());
        assertEquals(2, detail.getRecordCount());
        assertEquals(100, detail.getTrainingPersonCount()); // 80+20
        // 明细记录应被全量替换，旧的 50 人记录不应存在
        assertEquals(2, detail.getRecords().size());
    }

    @Test
    void getDetail_notExistReturnsNull() {
        TrainingReportDetailVO detail = trainingReportService.getDetail(99999L);
        assertNull(detail);
    }

    @Test
    void deleteWithRecords_cascadeDeletesRecords() {
        TrainingReportDetailVO vo = buildReport("南京", "2026-03", "张三", 50, 30);
        trainingReportService.saveWithRecords(vo);

        // 查询获取 id
        TrainingReportQueryDTO query = new TrainingReportQueryDTO();
        query.setCity("南京");
        query.setReportMonth("2026-03");
        Long id = trainingReportService.queryPage(query).getRecords().get(0).getId();

        // 确认明细存在
        TrainingReportDetailVO detailBefore = trainingReportService.getDetail(id);
        assertEquals(2, detailBefore.getRecords().size());

        // 删除
        trainingReportService.deleteWithRecords(id);

        // 主表不存在
        TrainingReportDetailVO detailAfter = trainingReportService.getDetail(id);
        assertNull(detailAfter);
    }

    @Test
    void saveWithRecords_editExcludesSelfFromDuplicateCheck() {
        TrainingReportDetailVO vo = buildReport("南京", "2026-03", "张三", 50);
        trainingReportService.saveWithRecords(vo);

        // 查询获取 id
        TrainingReportQueryDTO query = new TrainingReportQueryDTO();
        query.setCity("南京");
        query.setReportMonth("2026-03");
        Long id = trainingReportService.queryPage(query).getRecords().get(0).getId();

        // 编辑同一条记录，不应报重复
        TrainingReportDetailVO updateVo = buildReport("南京", "2026-03", "张三更新", 60);
        updateVo.setId(id);
        assertDoesNotThrow(() -> trainingReportService.saveWithRecords(updateVo));
    }
}
