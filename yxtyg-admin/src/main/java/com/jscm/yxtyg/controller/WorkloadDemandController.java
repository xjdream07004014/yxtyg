package com.jscm.yxtyg.controller;

import com.jscm.yxtyg.common.PageResult;
import com.jscm.yxtyg.common.Result;
import com.jscm.yxtyg.config.UserContext;
import com.jscm.yxtyg.dto.WorkloadDemandQueryDTO;
import com.jscm.yxtyg.dto.WorkloadFinalFillDTO;
import com.jscm.yxtyg.entity.WorkloadDemand;
import com.jscm.yxtyg.entity.WorkloadReminder;
import com.jscm.yxtyg.service.WorkloadDemandService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import javax.validation.Valid;
import java.util.List;
import java.util.Map;

/**
 * 工作量核定需求控制器
 */
@Slf4j
@RestController
@RequestMapping("/api/workload")
public class WorkloadDemandController {

    @Autowired
    private WorkloadDemandService workloadDemandService;

    /**
     * 批量导入需求Excel
     */
    @PostMapping("/import")
    public ResponseEntity<Result<Map<String, Object>>> importExcel(@RequestParam("file") MultipartFile file) {
        log.info("导入工作量核定需求Excel，文件名：{}，大小：{}字节", file.getOriginalFilename(), file.getSize());

        if (file.isEmpty()) {
            return ResponseEntity.ok(Result.error(400, "上传文件不能为空"));
        }

        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null || (!originalFilename.endsWith(".xlsx") && !originalFilename.endsWith(".xls"))) {
            return ResponseEntity.ok(Result.error(400, "请上传 .xlsx 或 .xls 格式的 Excel 文件"));
        }

        Map<String, Object> result = workloadDemandService.importExcel(file);

        int successCount = ((Number) result.get("successCount")).intValue();
        if (successCount == 0) {
            return ResponseEntity.ok(Result.error(400, "导入失败：Excel 中无可导入的有效数据"));
        }

        return ResponseEntity.ok(Result.success("导入成功", result));
    }

    /**
     * 下载导入模板（含示例数据）
     */
    @GetMapping("/template")
    public void downloadTemplate(HttpServletResponse response) {
        log.info("下载工作量核定需求导入模板");
        workloadDemandService.downloadTemplate(response);
    }

    /**
     * 导出空模板（仅表头）
     */
    @GetMapping("/exportTemplate")
    public void exportEmptyTemplate(HttpServletResponse response) {
        log.info("导出空模板");
        workloadDemandService.exportEmptyTemplate(response);
    }

    /**
     * 分页查询需求列表
     */
    @GetMapping("/list")
    public Result<PageResult<WorkloadDemand>> list(@Valid WorkloadDemandQueryDTO queryDTO) {
        log.info("查询工作量核定需求列表，条件：{}，操作人：{}", queryDTO, UserContext.getUsername());
        return Result.success(workloadDemandService.queryPage(queryDTO));
    }

    /**
     * 获取状态统计数量
     */
    @GetMapping("/statistics")
    public Result<Map<String, Object>> statistics() {
        log.info("查询工作量核定需求状态统计，操作人：{}", UserContext.getUsername());
        return Result.success(workloadDemandService.getStatusStatistics());
    }

    /**
     * 对指定需求发起催办
     */
    @PostMapping("/remind/{id}")
    public Result<WorkloadReminder> remind(@PathVariable Long id) {
        log.info("发起催办，需求ID：{}，操作人：{}", id, UserContext.getUsername());
        WorkloadReminder reminder = workloadDemandService.remind(id);
        return Result.success("催办成功", reminder);
    }

    /**
     * 查询某需求的催办记录
     */
    @GetMapping("/reminders/{demandId}")
    public Result<List<WorkloadReminder>> reminders(@PathVariable Long demandId) {
        log.info("查询催办记录，需求ID：{}", demandId);
        return Result.success(workloadDemandService.listReminders(demandId));
    }

    /**
     * 查询当前产品经理的待填写需求列表
     */
    @GetMapping("/pendingList")
    public Result<PageResult<WorkloadDemand>> pendingList(WorkloadDemandQueryDTO queryDTO) {
        log.info("查询待填写需求列表，条件：{}，操作人：{}", queryDTO, UserContext.getUsername());
        return Result.success(workloadDemandService.queryPendingList(queryDTO));
    }

    /**
     * 提交最终核定工作量
     */
    @PutMapping("/fillFinal/{id}")
    public Result<WorkloadDemand> fillFinal(@PathVariable Long id, @Valid @RequestBody WorkloadFinalFillDTO dto) {
        log.info("提交最终核定工作量，需求ID：{}，finalWorkload：{}，操作人：{}", id, dto.getFinalWorkload(), UserContext.getUsername());
        WorkloadDemand result = workloadDemandService.fillFinalWorkload(id, dto.getFinalWorkload());
        return Result.success("提交成功", result);
    }

    /**
     * 导出核算结果报表
     */
    @GetMapping("/export")
    public void export(WorkloadDemandQueryDTO queryDTO, HttpServletResponse response) {
        log.info("导出核算结果报表，条件：{}，操作人：{}", queryDTO, UserContext.getUsername());
        workloadDemandService.exportReport(queryDTO, response);
    }

    /**
     * 获取所有产品经理列表（去重）
     */
    @GetMapping("/productManagers")
    public Result<List<String>> productManagers() {
        log.debug("查询产品经理列表");
        return Result.success(workloadDemandService.listAllProductManagers());
    }

    /**
     * 获取所有归属系统列表（去重）
     */
    @GetMapping("/systemNames")
    public Result<List<String>> systemNames() {
        log.debug("查询归属系统列表");
        return Result.success(workloadDemandService.listAllSystemNames());
    }
}
