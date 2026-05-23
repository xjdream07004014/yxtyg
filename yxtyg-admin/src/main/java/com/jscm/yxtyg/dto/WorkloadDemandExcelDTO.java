package com.jscm.yxtyg.dto;

import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Data;

/**
 * 工作量核定需求 Excel 导入 DTO
 */
@Data
public class WorkloadDemandExcelDTO {

    @ExcelProperty("需求名称")
    private String demandName;

    @ExcelProperty("需求描述")
    private String demandDesc;

    @ExcelProperty("产品经理")
    private String productManager;

    @ExcelProperty("归属系统")
    private String systemName;

    @ExcelProperty("初核工作量")
    private String initialWorkload;

    @ExcelProperty("初核金额")
    private String initialAmount;
}
