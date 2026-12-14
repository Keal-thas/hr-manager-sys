package com.hrmanager.attendance.entity;

import com.hrmanager.common.PublishStatus;
import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("attendance_batch")
public class AttendanceBatch {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Integer batchYear;
    private Integer batchMonth;
    private PublishStatus status;
    private UploadMode uploadMode;
    private Long createdBy;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
    private LocalDateTime publishedAt;
}
