package com.jscm.yxtyg.controller;

import com.jscm.yxtyg.common.PageResult;
import com.jscm.yxtyg.common.Result;
import com.jscm.yxtyg.config.UserContext;
import com.jscm.yxtyg.dto.SysUserQueryDTO;
import com.jscm.yxtyg.entity.SysUser;
import com.jscm.yxtyg.service.SysUserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.Map;

/**
 * 系统用户控制器
 */
@Slf4j
@Validated
@RestController
@RequestMapping("/api/sysUser")
public class SysUserController {

    @Autowired
    private SysUserService sysUserService;

    /**
     * 分页查询用户列表
     */
    @GetMapping("/list")
    public Result<PageResult<SysUser>> list(SysUserQueryDTO queryDTO) {
        log.info("查询用户列表，条件：{}，操作人：{}", queryDTO, UserContext.getUsername());
        return Result.success(sysUserService.queryPage(queryDTO));
    }

    /**
     * 根据ID获取用户详情
     */
    @GetMapping("/{id}")
    public ResponseEntity<Result<SysUser>> getById(@PathVariable Long id) {
        log.info("获取用户详情，ID：{}，操作人：{}", id, UserContext.getUsername());
        SysUser user = sysUserService.getById(id);
        if (user == null) {
            return ResponseEntity.ok(Result.error(404, "用户不存在"));
        }
        return ResponseEntity.ok(Result.success(user));
    }

    /**
     * 新增用户
     */
    @PostMapping("/add")
    public Result<Void> add(@Valid @RequestBody SysUser sysUser) {
        log.info("新增用户：{}，操作人：{}", sysUser.getUsername(), UserContext.getUsername());
        sysUserService.saveUser(sysUser);
        log.info("新增用户成功：{}", sysUser.getUsername());
        return Result.success();
    }

    /**
     * 编辑用户
     */
    @PutMapping("/update")
    public Result<Void> update(@Valid @RequestBody SysUser sysUser) {
        log.info("更新用户，ID：{}，操作人：{}", sysUser.getId(), UserContext.getUsername());
        sysUserService.saveUser(sysUser);
        log.info("更新用户成功，ID：{}", sysUser.getId());
        return Result.success();
    }

    /**
     * 删除用户
     */
    @DeleteMapping("/delete/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        log.info("删除用户，ID：{}，操作人：{}", id, UserContext.getUsername());
        sysUserService.deleteUser(id);
        log.info("删除用户成功，ID：{}", id);
        return Result.success();
    }

    /**
     * 切换用户状态（启用/禁用）
     */
    @PutMapping("/toggleStatus/{id}")
    public Result<Void> toggleStatus(@PathVariable Long id) {
        log.info("切换用户状态，ID：{}，操作人：{}", id, UserContext.getUsername());
        sysUserService.toggleStatus(id);
        log.info("切换用户状态成功，ID：{}", id);
        return Result.success();
    }

    /**
     * 获取当前登录用户信息
     */
    @GetMapping("/current")
    public Result<Map<String, Object>> current() {
        log.info("获取当前用户信息：{}，角色：{}", UserContext.getUsername(), UserContext.getRole());
        return Result.success(sysUserService.getCurrentUser());
    }
}
