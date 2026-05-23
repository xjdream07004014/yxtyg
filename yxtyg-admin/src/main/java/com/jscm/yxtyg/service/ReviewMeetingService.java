package com.jscm.yxtyg.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.jscm.yxtyg.common.PageResult;
import com.jscm.yxtyg.dto.ReviewMeetingQueryDTO;
import com.jscm.yxtyg.entity.ReviewMeeting;

import javax.servlet.http.HttpServletResponse;

/**
 * 评审会议纪要服务接口
 */
public interface ReviewMeetingService extends IService<ReviewMeeting> {

    /**
     * 分页查询会议纪要
     */
    PageResult<ReviewMeeting> queryPage(ReviewMeetingQueryDTO queryDTO);

    /**
     * 导出Excel
     */
    void exportExcel(ReviewMeetingQueryDTO queryDTO, HttpServletResponse response);

    /**
     * 保存会议纪要（新增/更新，含校验）
     */
    void saveMeeting(ReviewMeeting reviewMeeting);

    /**
     * 删除会议纪要（含存在性校验）
     */
    void deleteMeeting(Long id);

}
