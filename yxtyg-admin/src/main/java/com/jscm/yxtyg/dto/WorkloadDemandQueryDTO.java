package com.jscm.yxtyg.dto;

import lombok.Data;

/**
 * 工作量核定需求查询条件DTO
 */
@Data
public class WorkloadDemandQueryDTO {

    /** 当前页 */
    private Long current = 1L;

    /** 每页条数 */
    private Long size = 10L;

    /** 状态 */
    private String status;

    /** 产品经理 */
    private String productManager;

    /** 归属系统 */
    private String systemName;

    /** 关键词（需求名称模糊匹配） */
    private String keyword;
}
