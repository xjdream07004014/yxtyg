package com.jscm.yxtyg.service.impl;

import com.jscm.yxtyg.common.PageResult;
import com.jscm.yxtyg.dto.ExperimenterQueryDTO;
import com.jscm.yxtyg.entity.Experimenter;
import com.jscm.yxtyg.exception.BusinessException;
import com.jscm.yxtyg.service.ExperimenterService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.Rollback;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 体验官管理服务集成测试
 *
 * 使用真实 MySQL 数据库，@Transactional 自动回滚
 * 测试范围：分页查询、接口人互斥、删除、全量查询
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
@Rollback
@DisplayName("体验官管理集成测试")
class ExperimenterServiceIntegrationTest {

    @Autowired
    private ExperimenterService experimenterService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void cleanUp() {
        // 清理体验官表和日志表，确保每个测试独立
        jdbcTemplate.execute("DELETE FROM t_experimenter_log");
        jdbcTemplate.execute("DELETE FROM t_experimenter");
        phoneCounter = 0;
    }

    // ==================== queryPage 分页查询 ====================

    @Test
    @DisplayName("分页查询-无条件：验证排序规则（接口人优先 > 地市 > 姓名）")
    void queryPage_unconditional_ordering() {
        // 准备数据
        saveExperimenter("张三", "苏州", 0);
        saveExperimenter("李四", "南京", 1); // 接口人
        saveExperimenter("王五", "苏州", 0);

        ExperimenterQueryDTO query = new ExperimenterQueryDTO();
        query.setCurrent(1L);
        query.setSize(10L);

        PageResult<Experimenter> result = experimenterService.queryPage(query);

        assertEquals(3, result.getTotal());
        List<Experimenter> records = result.getRecords();

        // 排序验证：接口人(李四) > 同地市按姓名(苏州:张三<王五) > 南京
        assertEquals("李四", records.get(0).getName(), "接口人应排在第一位");
        assertEquals("南京", records.get(0).getCity());
        assertEquals("张三", records.get(1).getName(), "同地市按姓名升序");
        assertEquals("苏州", records.get(1).getCity());
        assertEquals("王五", records.get(2).getName());
        assertEquals("苏州", records.get(2).getCity());
    }

    @Test
    @DisplayName("分页查询-按地市筛选")
    void queryPage_filterByCity() {
        saveExperimenter("张三", "苏州", 0);
        saveExperimenter("李四", "南京", 0);

        ExperimenterQueryDTO query = new ExperimenterQueryDTO();
        query.setCity("苏州");
        query.setCurrent(1L);
        query.setSize(10L);

        PageResult<Experimenter> result = experimenterService.queryPage(query);

        assertEquals(1, result.getTotal());
        assertEquals("苏州", result.getRecords().get(0).getCity());
    }

    @Test
    @DisplayName("分页查询-按姓名模糊筛选")
    void queryPage_filterByNameLike() {
        saveExperimenter("张三", "苏州", 0);
        saveExperimenter("张三丰", "南京", 0);
        saveExperimenter("李四", "无锡", 0);

        ExperimenterQueryDTO query = new ExperimenterQueryDTO();
        query.setName("张");
        query.setCurrent(1L);
        query.setSize(10L);

        PageResult<Experimenter> result = experimenterService.queryPage(query);

        assertEquals(2, result.getTotal());
    }

    @Test
    @DisplayName("分页查询-按接口人筛选")
    void queryPage_filterByContact() {
        saveExperimenter("张三", "苏州", 0);
        saveExperimenter("李四", "南京", 1);

        ExperimenterQueryDTO query = new ExperimenterQueryDTO();
        query.setIsContact(1);
        query.setCurrent(1L);
        query.setSize(10L);

        PageResult<Experimenter> result = experimenterService.queryPage(query);

        assertEquals(1, result.getTotal());
        assertEquals(1, result.getRecords().get(0).getIsContact());
    }

    @Test
    @DisplayName("分页查询-多条件组合筛选")
    void queryPage_combinedFilters() {
        saveExperimenter("张三", "苏州", 0);
        saveExperimenter("张三三", "苏州", 1);
        saveExperimenter("李四", "南京", 0);

        ExperimenterQueryDTO query = new ExperimenterQueryDTO();
        query.setCity("苏州");
        query.setName("张");
        query.setCurrent(1L);
        query.setSize(10L);

        PageResult<Experimenter> result = experimenterService.queryPage(query);

        assertEquals(2, result.getTotal());
    }

    // ==================== setContact 接口人互斥 ====================

    @Test
    @DisplayName("设置接口人-互斥：同一地市仅允许一个接口人")
    void setContact_mutualExclusion_sameCity() {
        // 创建同地市的两个体验官
        Experimenter e1 = createExperimenter("张三", "苏州", 0);
        Experimenter e2 = createExperimenter("李四", "苏州", 0);
        experimenterService.saveExperimenter(e1, "test");
        experimenterService.saveExperimenter(e2, "test");

        // 设置 e1 为接口人
        experimenterService.setContact(e1.getId(), 1);

        // 验证 e1 是接口人
        Experimenter updated1 = experimenterService.getById(e1.getId());
        assertEquals(1, updated1.getIsContact());

        // 设置 e2 为接口人，e1 应自动被取消
        experimenterService.setContact(e2.getId(), 1);

        Experimenter updated2 = experimenterService.getById(e2.getId());
        Experimenter refreshed1 = experimenterService.getById(e1.getId());

        assertEquals(1, updated2.getIsContact(), "e2 应为接口人");
        assertEquals(0, refreshed1.getIsContact(), "e1 应被自动取消接口人");
    }

    @Test
    @DisplayName("设置接口人-不同地市互不影响")
    void setContact_differentCity_noImpact() {
        Experimenter e1 = createExperimenter("张三", "苏州", 0);
        Experimenter e2 = createExperimenter("李四", "南京", 0);
        experimenterService.saveExperimenter(e1, "test");
        experimenterService.saveExperimenter(e2, "test");

        // 分别设置为接口人
        experimenterService.setContact(e1.getId(), 1);
        experimenterService.setContact(e2.getId(), 1);

        Experimenter updated1 = experimenterService.getById(e1.getId());
        Experimenter updated2 = experimenterService.getById(e2.getId());

        assertEquals(1, updated1.getIsContact(), "苏州接口人应保持");
        assertEquals(1, updated2.getIsContact(), "南京接口人应保持");
    }

    @Test
    @DisplayName("设置接口人-取消接口人")
    void setContact_cancelContact() {
        Experimenter e1 = createExperimenter("张三", "苏州", 0);
        experimenterService.saveExperimenter(e1, "test");
        experimenterService.setContact(e1.getId(), 1);

        // 取消接口人
        experimenterService.setContact(e1.getId(), 0);

        Experimenter updated = experimenterService.getById(e1.getId());
        assertEquals(0, updated.getIsContact());
    }

    @Test
    @DisplayName("设置接口人-记录不存在")
    void setContact_notFound() {
        BusinessException ex = assertThrows(BusinessException.class,
                () -> experimenterService.setContact(99999L, 1));
        assertEquals("体验官不存在", ex.getMessage());
    }

    // ==================== deleteExperimenter ====================

    @Test
    @DisplayName("删除体验官-成功")
    void deleteExperimenter_success() {
        Experimenter e = createExperimenter("张三", "苏州", 0);
        experimenterService.saveExperimenter(e, "test");
        Long id = e.getId();

        assertNotNull(experimenterService.getById(id));

        experimenterService.deleteExperimenter(id, "test");

        assertNull(experimenterService.getById(id));
    }

    // ==================== listAll ====================

    @Test
    @DisplayName("获取所有体验官-按地市+姓名排序")
    void listAll_ordering() {
        saveExperimenter("王五", "苏州", 0);
        saveExperimenter("张三", "南京", 0);
        saveExperimenter("李四", "苏州", 0);

        List<Experimenter> list = experimenterService.listAll();

        assertEquals(3, list.size());
        assertEquals("南京", list.get(0).getCity(), "按地市升序");
        assertEquals("张三", list.get(0).getName());
        assertEquals("苏州", list.get(1).getCity());
        assertEquals("李四", list.get(1).getName(), "同地市按姓名升序");
        assertEquals("苏州", list.get(2).getCity());
        assertEquals("王五", list.get(2).getName());
    }

    // ==================== 辅助方法 ====================

    private static int phoneCounter = 0;

    private String nextPhone() {
        return String.format("139%08d", ++phoneCounter);
    }

    private void saveExperimenter(String name, String city, int isContact) {
        Experimenter e = new Experimenter();
        e.setName(name);
        e.setPhone(nextPhone());
        e.setCity(city);
        e.setIsContact(isContact);
        e.setEmail("");
        e.setRole("");
        e.setRemark("");
        experimenterService.saveExperimenter(e, "test");
    }

    private Experimenter createExperimenter(String name, String city, int isContact) {
        Experimenter e = new Experimenter();
        e.setName(name);
        e.setPhone(nextPhone());
        e.setCity(city);
        e.setIsContact(isContact);
        e.setEmail("");
        e.setRole("");
        e.setRemark("");
        return e;
    }
}
