package com.jscm.yxtyg.dto;

import lombok.Data;

/**
 * 系统用户查询条件DTO
 */
@Data
public class SysUserQueryDTO {

    /** 当前页 */
    private Long current = 1L;

    /** 每页条数 */
    private Long size = 10L;

    /** 用户名（模糊匹配） */
    private String username;

    /** 真实姓名（模糊匹配） */
    private String realName;

    /** 角色 */
    private String role;

    /** 状态：0-禁用, 1-启用 */
    private Integer status;
}
