package com.jscm.yxtyg.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.jscm.yxtyg.common.PageResult;
import com.jscm.yxtyg.dto.WorkloadDemandQueryDTO;
import com.jscm.yxtyg.entity.WorkloadDemand;
import com.jscm.yxtyg.dto.WorkloadFinalFillDTO;
import com.jscm.yxtyg.entity.WorkloadReminder;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 工作量核定需求服务接口
 */

/**
 * 工作量核定需求服务接口
 */
public interface WorkloadDemandService extends IService<WorkloadDemand> {

    /**
     * 批量导入需求Excel
     *
     * @param file Excel文件
     * @return 导入结果
     */
    Map<String, Object> importExcel(MultipartFile file);

    /**
     * 下载导入模板（含示例数据）
     *
     * @param response HTTP响应
     */
    void downloadTemplate(HttpServletResponse response);

    /**
     * 导出空模板（仅表头）
     *
     * @param response HTTP响应
     */
    void exportEmptyTemplate(HttpServletResponse response);

    /**
     * 分页查询需求列表
     *
     * @param queryDTO 查询条件
     * @return 分页结果
     */
    PageResult<WorkloadDemand> queryPage(WorkloadDemandQueryDTO queryDTO);

    /**
     * 获取状态统计数量
     *
     * @return 统计结果
     */
    Map<String, Object> getStatusStatistics();

    /**
     * 对指定需求发起催办
     *
     * @param id 需求ID
     * @return 催办记录
     */
    WorkloadReminder remind(Long id);

    /**
     * 查询某需求的催办记录
     *
     * @param demandId 需求ID
     * @return 催办记录列表
     */
    List<WorkloadReminder> listReminders(Long demandId);

    /**
     * 查询当前产品经理的待填写需求列表
     *
     * @param queryDTO 分页参数
     * @return 分页结果
     */
    PageResult<WorkloadDemand> queryPendingList(WorkloadDemandQueryDTO queryDTO);

    /**
     * 提交最终核定工作量
     *
     * @param id 需求ID
     * @param finalWorkload 最终核定工作量
     * @return 更新后的需求实体
     */
    WorkloadDemand fillFinalWorkload(Long id, BigDecimal finalWorkload);

    /**
     * 导出核算结果报表
     *
     * @param queryDTO 筛选条件
     * @param response HTTP响应
     */
    void exportReport(WorkloadDemandQueryDTO queryDTO, HttpServletResponse response);

    /**
     * 获取所有产品经理列表（去重）
     *
     * @return 产品经理名称列表
     */
    List<String> listAllProductManagers();

    /**
     * 获取所有归属系统列表（去重）
     *
     * @return 系统名称列表
     */
    List<String> listAllSystemNames();
}
