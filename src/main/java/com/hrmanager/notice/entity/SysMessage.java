package com.hrmanager.notice.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("sys_message")
@Schema(description = "站内消息")
public class SysMessage {

    @Schema(description = "消息 ID")
    @TableId(type = IdType.AUTO)
    private Long id;
    @Schema(description = "接收人 ID")
    private Long userId;
    @Schema(description = "消息类型",
            allowableValues = {"NOTICE", "ATTENDANCE", "ATTENDANCE_REMIND", "ATTENDANCE_ABNORMAL"})
    private String type;
    @Schema(description = "标题")
    private String title;
    @Schema(description = "内容")
    private String content;
    @Schema(description = "关联的通知 ID 或考勤批次 ID")
    private Long bizId;
    @Schema(description = "是否已读")
    private Boolean readFlag;
    @Schema(description = "创建时间")
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
