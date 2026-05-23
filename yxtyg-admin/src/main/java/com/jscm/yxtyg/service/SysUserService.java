package com.jscm.yxtyg.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.jscm.yxtyg.common.PageResult;
import com.jscm.yxtyg.dto.SysUserQueryDTO;
import com.jscm.yxtyg.entity.SysUser;

import java.util.Map;

/**
 * 系统用户服务接口
 */
public interface SysUserService extends IService<SysUser> {

    /**
     * 分页查询用户列表
     *
     * @param queryDTO 查询条件
     * @return 分页结果
     */
    PageResult<SysUser> queryPage(SysUserQueryDTO queryDTO);

    /**
     * 新增或编辑用户
     *
     * @param sysUser 用户实体
     */
    void saveUser(SysUser sysUser);

    /**
     * 删除用户
     *
     * @param id 用户ID
     */
    void deleteUser(Long id);

    /**
     * 切换用户状态（启用/禁用）
     *
     * @param id 用户ID
     */
    void toggleStatus(Long id);

    /**
     * 获取当前登录用户信息
     *
     * @return 当前用户信息（脱敏）
     */
    Map<String, Object> getCurrentUser();
}
