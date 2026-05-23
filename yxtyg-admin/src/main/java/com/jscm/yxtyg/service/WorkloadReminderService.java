package com.jscm.yxtyg.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.jscm.yxtyg.entity.WorkloadReminder;

import java.util.List;

/**
 * 催办记录服务接口
 */
public interface WorkloadReminderService extends IService<WorkloadReminder> {

    /**
     * 根据需求ID查询催办记录
     *
     * @param demandId 需求ID
     * @return 催办记录列表
     */
    List<WorkloadReminder> listByDemandId(Long demandId);
}
