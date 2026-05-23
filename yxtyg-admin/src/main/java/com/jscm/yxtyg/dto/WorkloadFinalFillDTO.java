package com.jscm.yxtyg.dto;

import lombok.Data;

import javax.validation.constraints.NotNull;
import java.math.BigDecimal;

/**
 * 最终核定工作量提交DTO
 */
@Data
public class WorkloadFinalFillDTO {

    /** 最终核定工作量（人天），必填且必须大于0 */
    @NotNull(message = "最终核定工作量必填")
    private BigDecimal finalWorkload;
}
