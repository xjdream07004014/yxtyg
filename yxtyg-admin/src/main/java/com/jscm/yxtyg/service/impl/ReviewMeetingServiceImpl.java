package com.jscm.yxtyg.service.impl;

import com.alibaba.excel.EasyExcel;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.jscm.yxtyg.common.PageResult;
import com.jscm.yxtyg.dto.ReviewMeetingQueryDTO;
import com.jscm.yxtyg.entity.ReviewMeeting;
import com.jscm.yxtyg.exception.BusinessException;
import com.jscm.yxtyg.mapper.ReviewMeetingMapper;
import com.jscm.yxtyg.service.ReviewMeetingService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 评审会议纪要服务实现类
 */
@Slf4j
@Service
public class ReviewMeetingServiceImpl extends ServiceImpl<ReviewMeetingMapper, ReviewMeeting> implements ReviewMeetingService {

    @Override
    public PageResult<ReviewMeeting> queryPage(ReviewMeetingQueryDTO queryDTO) {
        log.debug("查询评审会议纪要列表，条件：{}", queryDTO);
        
        LambdaQueryWrapper<ReviewMeeting> wrapper = buildQueryWrapper(queryDTO);
        
        Page<ReviewMeeting> page = new Page<>(queryDTO.getCurrent(), queryDTO.getSize());
        Page<ReviewMeeting> result = this.page(page, wrapper);
        
        log.info("查询评审会议纪要列表完成，共{}条记录", result.getTotal());
        return PageResult.of(result);
    }

    @Override
    public void exportExcel(ReviewMeetingQueryDTO queryDTO, HttpServletResponse response) {
        log.info("开始导出评审会议纪要Excel，条件：{}", queryDTO);
        
        try {
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setCharacterEncoding("utf-8");
            String fileName = URLEncoder.encode("评审会议纪要", "UTF-8").replaceAll("\\+", "%20");
            response.setHeader("Content-disposition", "attachment;filename*=utf-8''" + fileName + ".xlsx");

            LambdaQueryWrapper<ReviewMeeting> wrapper = buildQueryWrapper(queryDTO);
            List<ReviewMeeting> list = this.list(wrapper);
            
            EasyExcel.write(response.getOutputStream(), ReviewMeeting.class)
                    .sheet("评审会议纪要")
                    .doWrite(list);
            
            log.info("导出评审会议纪要完成，共{}条记录", list.size());
        } catch (IOException e) {
            log.error("导出评审会议纪要Excel失败", e);
            throw new RuntimeException("导出失败", e);
        }
    }

    /**
     * 构建查询条件Wrapper（供分页查询和导出复用）
     */
    private LambdaQueryWrapper<ReviewMeeting> buildQueryWrapper(ReviewMeetingQueryDTO queryDTO) {
        LambdaQueryWrapper<ReviewMeeting> wrapper = new LambdaQueryWrapper<>();
        
        // 会议时间范围查询
        if (StringUtils.hasText(queryDTO.getMeetingTimeStart())) {
            LocalDateTime startTime = LocalDateTime.parse(queryDTO.getMeetingTimeStart() + "T00:00:00");
            wrapper.ge(ReviewMeeting::getMeetingTime, startTime);
        }
        if (StringUtils.hasText(queryDTO.getMeetingTimeEnd())) {
            LocalDateTime endTime = LocalDateTime.parse(queryDTO.getMeetingTimeEnd() + "T23:59:59");
            wrapper.le(ReviewMeeting::getMeetingTime, endTime);
        }
        
        // 与会人员姓名模糊查询（JSON字段精确查询，避免匹配到key）
        if (StringUtils.hasText(queryDTO.getParticipantName())) {
            wrapper.apply("JSON_SEARCH(participants, 'one', {0}) IS NOT NULL", "%" + queryDTO.getParticipantName() + "%");
        }
        
        wrapper.orderByDesc(ReviewMeeting::getMeetingTime);
        return wrapper;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveMeeting(ReviewMeeting reviewMeeting) {
        // 参数校验
        if (!StringUtils.hasText(reviewMeeting.getDemandNo())) {
            throw new BusinessException(400, "评审方案需求号不能为空");
        }
        if (!StringUtils.hasText(reviewMeeting.getTitle())) {
            throw new BusinessException(400, "标题不能为空");
        }
        if (reviewMeeting.getMeetingTime() == null) {
            throw new BusinessException(400, "会议时间不能为空");
        }

        boolean isNew = reviewMeeting.getId() == null;
        if (isNew) {
            reviewMeeting.setCreateTime(LocalDateTime.now());
            reviewMeeting.setUpdateTime(LocalDateTime.now());
            this.save(reviewMeeting);
            log.info("新增会议纪要成功，ID：{}，需求号：{}", reviewMeeting.getId(), reviewMeeting.getDemandNo());
        } else {
            // 编辑时校验存在性
            ReviewMeeting existing = this.getById(reviewMeeting.getId());
            if (existing == null) {
                throw new BusinessException(400, "会议纪要不存在");
            }
            reviewMeeting.setUpdateTime(LocalDateTime.now());
            this.updateById(reviewMeeting);
            log.info("更新会议纪要成功，ID：{}，需求号：{}", reviewMeeting.getId(), reviewMeeting.getDemandNo());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteMeeting(Long id) {
        ReviewMeeting existing = this.getById(id);
        if (existing == null) {
            throw new BusinessException(400, "会议纪要不存在");
        }
        this.removeById(id);
        log.info("删除会议纪要成功，ID：{}，需求号：{}", id, existing.getDemandNo());
    }

}
