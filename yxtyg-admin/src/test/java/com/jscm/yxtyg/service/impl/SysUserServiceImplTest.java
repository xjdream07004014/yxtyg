package com.jscm.yxtyg.service.impl;

import com.jscm.yxtyg.entity.SysUser;
import com.jscm.yxtyg.exception.BusinessException;
import com.jscm.yxtyg.mapper.SysUserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * 系统用户服务实现类单元测试
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("系统用户管理服务单元测试")
class SysUserServiceImplTest {

    @InjectMocks
    private SysUserServiceImpl sysUserService;

    @Mock
    private SysUserMapper sysUserMapper;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(sysUserService, "baseMapper", sysUserMapper);
    }

    // ==================== saveUser - 校验测试 ====================

    @Test
    @DisplayName("保存-失败：用户名为空")
    void saveUser_fail_usernameEmpty() {
        SysUser user = createValidUser(null, "", "张三", "123456", "product_manager");

        BusinessException ex = assertThrows(BusinessException.class,
                () -> sysUserService.saveUser(user));

        assertEquals("用户名不能为空", ex.getMessage());
    }

    @Test
    @DisplayName("保存-失败：真实姓名为空")
    void saveUser_fail_realNameEmpty() {
        SysUser user = createValidUser(null, "pm01", "", "123456", "product_manager");

        BusinessException ex = assertThrows(BusinessException.class,
                () -> sysUserService.saveUser(user));

        assertEquals("真实姓名不能为空", ex.getMessage());
    }

    @Test
    @DisplayName("保存-失败：密码为空")
    void saveUser_fail_passwordEmpty() {
        SysUser user = createValidUser(null, "pm01", "张三", "", "product_manager");

        BusinessException ex = assertThrows(BusinessException.class,
                () -> sysUserService.saveUser(user));

        assertEquals("密码不能为空", ex.getMessage());
    }

    @Test
    @DisplayName("保存-失败：角色为空")
    void saveUser_fail_roleEmpty() {
        SysUser user = createValidUser(null, "pm01", "张三", "123456", "");

        BusinessException ex = assertThrows(BusinessException.class,
                () -> sysUserService.saveUser(user));

        assertEquals("角色不能为空", ex.getMessage());
    }

    @Test
    @DisplayName("保存-失败：角色不合法")
    void saveUser_fail_roleInvalid() {
        SysUser user = createValidUser(null, "pm01", "张三", "123456", "invalid_role");

        BusinessException ex = assertThrows(BusinessException.class,
                () -> sysUserService.saveUser(user));

        assertEquals("角色不合法，请选择：产品经理/开发管理员/系统管理员", ex.getMessage());
    }

    @Test
    @DisplayName("保存-失败：用户名重复")
    void saveUser_fail_usernameDuplicate() {
        SysUser user = createValidUser(null, "pm01", "张三", "123456", "product_manager");

        when(sysUserMapper.selectOne(any())).thenReturn(new SysUser());

        BusinessException ex = assertThrows(BusinessException.class,
                () -> sysUserService.saveUser(user));

        assertEquals("用户名已存在", ex.getMessage());
    }

    @Test
    @DisplayName("保存-成功：新增用户")
    void saveUser_success_add() {
        SysUser user = createValidUser(null, "pm01", "张三", "123456", "product_manager");

        when(sysUserMapper.selectOne(any())).thenReturn(null);
        when(sysUserMapper.insert(any())).thenReturn(1);

        assertDoesNotThrow(() -> sysUserService.saveUser(user));
        assertNotNull(user.getCreateTime());
        assertEquals(1, user.getStatus());
    }

    @Test
    @DisplayName("保存-成功：编辑用户")
    void saveUser_success_update() {
        SysUser existing = createValidUser(1L, "pm01", "张三", "123456", "product_manager");
        existing.setStatus(1);

        SysUser update = createValidUser(1L, "pm01_new", "张三三", "654321", "dev_admin");

        when(sysUserMapper.selectById(1L)).thenReturn(existing);
        when(sysUserMapper.selectOne(any())).thenReturn(null);
        when(sysUserMapper.updateById(any())).thenReturn(1);

        sysUserService.saveUser(update);

        // 编辑时不允许修改用户名，应保持原用户名
        assertEquals("pm01", update.getUsername());
    }

    // ==================== deleteUser - 校验测试 ====================

    @Test
    @DisplayName("删除-失败：用户不存在")
    void deleteUser_fail_notFound() {
        when(sysUserMapper.selectById(999L)).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> sysUserService.deleteUser(999L));

        assertEquals("用户不存在", ex.getMessage());
        verify(sysUserMapper, never()).deleteById(any());
    }

    // ==================== toggleStatus - 测试 ====================

    @Test
    @DisplayName("切换状态-成功：启用→禁用")
    void toggleStatus_success_disable() {
        SysUser user = createValidUser(1L, "pm01", "张三", "123456", "product_manager");
        user.setStatus(1);

        when(sysUserMapper.selectById(1L)).thenReturn(user);
        when(sysUserMapper.updateById(any())).thenReturn(1);

        assertDoesNotThrow(() -> sysUserService.toggleStatus(1L));
        assertEquals(0, user.getStatus());
    }

    @Test
    @DisplayName("切换状态-成功：禁用→启用")
    void toggleStatus_success_enable() {
        SysUser user = createValidUser(1L, "pm01", "张三", "123456", "product_manager");
        user.setStatus(0);

        when(sysUserMapper.selectById(1L)).thenReturn(user);
        when(sysUserMapper.updateById(any())).thenReturn(1);

        assertDoesNotThrow(() -> sysUserService.toggleStatus(1L));
        assertEquals(1, user.getStatus());
    }

    // ==================== 辅助方法 ====================

    private SysUser createValidUser(Long id, String username, String realName, String password, String role) {
        SysUser user = new SysUser();
        user.setId(id);
        user.setUsername(username);
        user.setRealName(realName);
        user.setPassword(password);
        user.setRole(role);
        user.setStatus(1);
        return user;
    }
}
