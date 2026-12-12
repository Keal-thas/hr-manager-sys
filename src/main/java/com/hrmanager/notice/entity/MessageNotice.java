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
@TableName("message_notice")
@Schema(description = "通知")
public class MessageNotice {

    @Schema(description = "通知 ID")
    @TableId(type = IdType.AUTO)
    private Long id;
    @Schema(description = "标题")
    private String title;
    @Schema(description = "内容")
    private String content;
    @Schema(description = "发送对象类型", allowableValues = {"ALL", "DEPT", "USER"})
    private String targetType;
    @Schema(description = "逗号分隔的部门或用户 ID")
    private String targetIds;
    @Schema(description = "发布人 ID")
    private Long publisherId;
    @Schema(description = "状态", allowableValues = {"PUBLISHED"})
    private String status;
    @Schema(description = "发布时间")
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
