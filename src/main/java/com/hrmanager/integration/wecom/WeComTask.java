package com.hrmanager.integration.wecom;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 企业微信推送任务, 见 ADR-018. */
@Data
@TableName("wecom_task")
public class WeComTask {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private String scene;
    private String title;
    private String content;
    /** 提交任务时那次请求的 trace_id, 发送时的日志沿用它. */
    private String traceId;
    private WeComTaskStatus status;
    private Integer attempts;
    private LocalDateTime nextAttemptAt;
    private LocalDateTime lockedUntil;
    private String lastError;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
