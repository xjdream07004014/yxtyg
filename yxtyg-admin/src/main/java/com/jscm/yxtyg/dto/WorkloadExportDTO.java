package com.jscm.yxtyg.dto;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import com.alibaba.excel.annotation.write.style.HeadRowHeight;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 工作量核算报表导出 DTO
 */
@Data
@HeadRowHeight(20)
public class WorkloadExportDTO {

    @ExcelProperty("需求名称")
    @ColumnWidth(30)
    private String demandName;

    @ExcelProperty("产品经理")
    @ColumnWidth(12)
    private String productManager;

    @ExcelProperty("归属系统")
    @ColumnWidth(20)
    private String systemName;

    @ExcelProperty("初核工作量（人天）")
    @ColumnWidth(18)
    private BigDecimal initialWorkload;

    @ExcelProperty("最终核定工作量（人天）")
    @ColumnWidth(20)
    private BigDecimal finalWorkload;

    @ExcelProperty("核减工作量（人天）")
    @ColumnWidth(18)
    private BigDecimal reducedWorkload;

    @ExcelProperty("状态")
    @ColumnWidth(10)
    private String status;
}
