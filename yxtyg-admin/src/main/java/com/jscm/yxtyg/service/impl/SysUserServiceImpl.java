package com.jscm.yxtyg.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.jscm.yxtyg.common.PageResult;
import com.jscm.yxtyg.common.constants.UserRole;
import com.jscm.yxtyg.config.UserContext;
import com.jscm.yxtyg.dto.SysUserQueryDTO;
import com.jscm.yxtyg.entity.SysUser;
import com.jscm.yxtyg.exception.BusinessException;
import com.jscm.yxtyg.mapper.SysUserMapper;
import com.jscm.yxtyg.service.SysUserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * 系统用户服务实现类
 */
@Slf4j
@Service
public class SysUserServiceImpl extends ServiceImpl<SysUserMapper, SysUser> implements SysUserService {

    @Override
    public PageResult<SysUser> queryPage(SysUserQueryDTO queryDTO) {
        log.debug("查询用户列表，条件：{}", queryDTO);

        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();

        if (StringUtils.hasText(queryDTO.getUsername())) {
            wrapper.like(SysUser::getUsername, queryDTO.getUsername());
        }
        if (StringUtils.hasText(queryDTO.getRealName())) {
            wrapper.like(SysUser::getRealName, queryDTO.getRealName());
        }
        if (StringUtils.hasText(queryDTO.getRole())) {
            wrapper.eq(SysUser::getRole, queryDTO.getRole());
        }
        if (queryDTO.getStatus() != null) {
            wrapper.eq(SysUser::getStatus, queryDTO.getStatus());
        }

        wrapper.orderByDesc(SysUser::getCreateTime);

        Page<SysUser> page = new Page<>(queryDTO.getCurrent(), queryDTO.getSize());
        Page<SysUser> result = this.page(page, wrapper);

        log.info("查询用户列表完成，共{}条记录", result.getTotal());
        return PageResult.of(result);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveUser(SysUser sysUser) {
        log.info("保存用户，ID：{}，用户名：{}，角色：{}", sysUser.getId(), sysUser.getUsername(), sysUser.getRole());

        // 校验必填字段
        if (!StringUtils.hasText(sysUser.getUsername())) {
            throw new BusinessException(400, "用户名不能为空");
        }
        if (!StringUtils.hasText(sysUser.getRealName())) {
            throw new BusinessException(400, "真实姓名不能为空");
        }
        if (!StringUtils.hasText(sysUser.getPassword())) {
            throw new BusinessException(400, "密码不能为空");
        }
        if (!StringUtils.hasText(sysUser.getRole())) {
            throw new BusinessException(400, "角色不能为空");
        }

        // 角色校验
        String role = sysUser.getRole();
        if (!UserRole.PRODUCT_MANAGER.equals(role) && !UserRole.DEV_ADMIN.equals(role) && !UserRole.SYS_ADMIN.equals(role)) {
            throw new BusinessException(400, "角色不合法，请选择：产品经理/开发管理员/系统管理员");
        }

        // 用户名唯一性校验
        checkUsernameUnique(sysUser);

        boolean isNew = sysUser.getId() == null;
        if (isNew) {
            // 新增时设置默认状态为启用
            if (sysUser.getStatus() == null) {
                sysUser.setStatus(1);
            }
            sysUser.setCreateTime(LocalDateTime.now());
            sysUser.setUpdateTime(LocalDateTime.now());
            this.save(sysUser);
            log.info("新增用户成功，ID：{}，用户名：{}", sysUser.getId(), sysUser.getUsername());
        } else {
            // 编辑时不允许修改用户名
            SysUser existing = this.getById(sysUser.getId());
            if (existing == null) {
                throw new BusinessException(400, "用户不存在");
            }
            // 保持原有用户名和创建时间
            sysUser.setUsername(existing.getUsername());
            sysUser.setCreateTime(existing.getCreateTime());
            sysUser.setUpdateTime(LocalDateTime.now());
            this.updateById(sysUser);
            log.info("更新用户成功，ID：{}，用户名：{}", sysUser.getId(), sysUser.getUsername());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteUser(Long id) {
        log.info("删除用户，ID：{}", id);
        SysUser user = this.getById(id);
        if (user == null) {
            throw new BusinessException(400, "用户不存在");
        }
        this.removeById(id);
        log.info("删除用户成功，ID：{}，用户名：{}", id, user.getUsername());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void toggleStatus(Long id) {
        log.info("切换用户状态，ID：{}", id);
        SysUser user = this.getById(id);
        if (user == null) {
            throw new BusinessException(400, "用户不存在");
        }
        Integer newStatus = user.getStatus() != null && user.getStatus() == 1 ? 0 : 1;
        user.setStatus(newStatus);
        user.setUpdateTime(LocalDateTime.now());
        this.updateById(user);
        log.info("切换用户状态成功，ID：{}，用户名：{}，新状态：{}", id, user.getUsername(), newStatus);
    }

    @Override
    public Map<String, Object> getCurrentUser() {
        Map<String, Object> result = new HashMap<>();
        result.put("username", UserContext.getUsername());
        result.put("role", UserContext.getRole());
        return result;
    }

    /**
     * 校验用户名唯一性
     */
    private void checkUsernameUnique(SysUser sysUser) {
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysUser::getUsername, sysUser.getUsername());
        // 编辑时排除自身
        if (sysUser.getId() != null) {
            wrapper.ne(SysUser::getId, sysUser.getId());
        }
        SysUser existing = this.getOne(wrapper);
        if (existing != null) {
            throw new BusinessException(400, "用户名已存在");
        }
    }
}
