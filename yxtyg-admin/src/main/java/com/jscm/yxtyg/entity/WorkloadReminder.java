package com.jscm.yxtyg.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 催办记录实体类
 */
@Data
@TableName("t_workload_reminder")
public class WorkloadReminder implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 需求ID */
    private Long demandId;

    /** 被催办的产品经理 */
    private String productManager;

    /** 催办人 */
    private String operator;

    /** 催办时间 */
    private LocalDateTime reminderTime;
}
