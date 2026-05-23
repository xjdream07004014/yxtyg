package com.jscm.yxtyg.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.jscm.yxtyg.entity.WorkloadReminder;
import com.jscm.yxtyg.mapper.WorkloadReminderMapper;
import com.jscm.yxtyg.service.WorkloadReminderService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 催办记录服务实现类
 */
@Slf4j
@Service
public class WorkloadReminderServiceImpl extends ServiceImpl<WorkloadReminderMapper, WorkloadReminder> implements WorkloadReminderService {

    @Override
    public List<WorkloadReminder> listByDemandId(Long demandId) {
        log.debug("查询需求{}的催办记录", demandId);
        LambdaQueryWrapper<WorkloadReminder> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(WorkloadReminder::getDemandId, demandId);
        wrapper.orderByDesc(WorkloadReminder::getReminderTime);
        List<WorkloadReminder> list = this.list(wrapper);
        log.debug("查询到{}条催办记录", list.size());
        return list;
    }
}
