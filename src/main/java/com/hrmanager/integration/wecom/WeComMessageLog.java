package com.hrmanager.integration.wecom;

import io.swagger.v3.oas.annotations.media.Schema;
import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("wecom_message_log")
@Schema(description = "企业微信发送日志")
public class WeComMessageLog {

    public static final String STATUS_SENT = "SENT";
    public static final String STATUS_FAILED = "FAILED";
    public static final String STATUS_SKIPPED = "SKIPPED";

    @Schema(description = "日志 ID")
    @TableId(type = IdType.AUTO)
    private Long id;
    @Schema(description = "接收人 ID")
    private Long userId;
    @Schema(description = "工号")
    private String employeeNo;
    @Schema(description = "企业微信 UserID")
    private String wecomUserId;
    @Schema(description = "消息场景")
    private String scene;
    @Schema(description = "标题")
    private String title;
    @Schema(description = "内容")
    private String content;
    @Schema(description = "发送结果", allowableValues = {"SENT", "FAILED", "SKIPPED"})
    private String status;
    @Schema(description = "企业微信错误码")
    private Integer errcode;
    @Schema(description = "错误信息")
    private String errmsg;
    @Schema(description = "发送时间")
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
