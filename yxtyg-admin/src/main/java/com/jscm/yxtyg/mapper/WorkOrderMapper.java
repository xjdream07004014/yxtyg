package com.jscm.yxtyg.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.jscm.yxtyg.entity.WorkOrder;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 工单Mapper接口
 */
@Mapper
public interface WorkOrderMapper extends BaseMapper<WorkOrder> {

    /**
     * 查询去重的工单状态列表
     *
     * @return 状态列表
     */
    @Select("SELECT DISTINCT status FROM t_work_order WHERE status IS NOT NULL AND status != ''")
    List<String> selectDistinctStatus();
}
