package com.jscm.yxtyg.service.impl;

import com.jscm.yxtyg.common.PageResult;
import com.jscm.yxtyg.dto.SysUserQueryDTO;
import com.jscm.yxtyg.entity.SysUser;
import com.jscm.yxtyg.exception.BusinessException;
import com.jscm.yxtyg.service.SysUserService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.Rollback;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 系统用户服务集成测试
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Transactional
@Rollback
@Sql(scripts = "/sql/init-sys-user.sql", executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD)
@DisplayName("系统用户管理集成测试")
class SysUserServiceIntegrationTest {

    @Autowired
    private SysUserService sysUserService;

    @Test
    @DisplayName("分页查询-默认条件")
    void queryPage_default() {
        SysUserQueryDTO queryDTO = new SysUserQueryDTO();
        queryDTO.setCurrent(1L);
        queryDTO.setSize(10L);

        PageResult<SysUser> result = sysUserService.queryPage(queryDTO);

        assertNotNull(result);
        assertTrue(result.getTotal() >= 0);
    }

    @Test
    @DisplayName("新增用户-成功")
    void saveUser_success() {
        SysUser user = new SysUser();
        user.setUsername("test_pm_01");
        user.setRealName("测试产品经理");
        user.setPassword("123456");
        user.setRole("product_manager");
        user.setStatus(1);

        assertDoesNotThrow(() -> sysUserService.saveUser(user));
        assertNotNull(user.getId());
    }

    @Test
    @DisplayName("新增用户-失败：用户名重复")
    void saveUser_fail_duplicate() {
        SysUser user1 = new SysUser();
        user1.setUsername("test_dup");
        user1.setRealName("测试1");
        user1.setPassword("123456");
        user1.setRole("product_manager");
        sysUserService.saveUser(user1);

        SysUser user2 = new SysUser();
        user2.setUsername("test_dup");
        user2.setRealName("测试2");
        user2.setPassword("123456");
        user2.setRole("dev_admin");

        BusinessException ex = assertThrows(BusinessException.class,
                () -> sysUserService.saveUser(user2));

        assertEquals("用户名已存在", ex.getMessage());
    }

    @Test
    @DisplayName("编辑用户-成功")
    void updateUser_success() {
        SysUser user = new SysUser();
        user.setUsername("test_update");
        user.setRealName("更新前");
        user.setPassword("123456");
        user.setRole("product_manager");
        sysUserService.saveUser(user);

        SysUser update = new SysUser();
        update.setId(user.getId());
        update.setUsername("test_update"); // 保持原用户名
        update.setRealName("更新后");
        update.setPassword("654321");
        update.setRole("dev_admin");
        update.setStatus(1);

        assertDoesNotThrow(() -> sysUserService.saveUser(update));

        SysUser result = sysUserService.getById(user.getId());
        assertEquals("更新后", result.getRealName());
        assertEquals("dev_admin", result.getRole());
    }

    @Test
    @DisplayName("切换状态-成功")
    void toggleStatus_success() {
        SysUser user = new SysUser();
        user.setUsername("test_toggle");
        user.setRealName("状态测试");
        user.setPassword("123456");
        user.setRole("product_manager");
        user.setStatus(1);
        sysUserService.saveUser(user);

        sysUserService.toggleStatus(user.getId());

        SysUser result = sysUserService.getById(user.getId());
        assertEquals(0, result.getStatus());

        sysUserService.toggleStatus(user.getId());

        SysUser result2 = sysUserService.getById(user.getId());
        assertEquals(1, result2.getStatus());
    }

    @Test
    @DisplayName("删除用户-成功")
    void deleteUser_success() {
        SysUser user = new SysUser();
        user.setUsername("test_delete");
        user.setRealName("删除测试");
        user.setPassword("123456");
        user.setRole("product_manager");
        sysUserService.saveUser(user);

        Long id = user.getId();
        sysUserService.deleteUser(id);

        assertNull(sysUserService.getById(id));
    }

    @Test
    @DisplayName("删除用户-失败：不存在")
    void deleteUser_fail_notFound() {
        BusinessException ex = assertThrows(BusinessException.class,
                () -> sysUserService.deleteUser(99999L));

        assertEquals("用户不存在", ex.getMessage());
    }

    @Test
    @DisplayName("分页查询-按角色筛选")
    void queryPage_filterByRole() {
        SysUserQueryDTO queryDTO = new SysUserQueryDTO();
        queryDTO.setCurrent(1L);
        queryDTO.setSize(10L);
        queryDTO.setRole("product_manager");

        PageResult<SysUser> result = sysUserService.queryPage(queryDTO);

        assertNotNull(result);
        result.getRecords().forEach(user ->
            assertEquals("product_manager", user.getRole())
        );
    }

    @Test
    @DisplayName("分页查询-按状态筛选")
    void queryPage_filterByStatus() {
        SysUserQueryDTO queryDTO = new SysUserQueryDTO();
        queryDTO.setCurrent(1L);
        queryDTO.setSize(10L);
        queryDTO.setStatus(1);

        PageResult<SysUser> result = sysUserService.queryPage(queryDTO);

        assertNotNull(result);
        result.getRecords().forEach(user ->
            assertEquals(1, user.getStatus())
        );
    }
}
