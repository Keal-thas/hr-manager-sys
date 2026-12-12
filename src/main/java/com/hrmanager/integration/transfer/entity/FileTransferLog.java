package com.hrmanager.integration.transfer.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("file_transfer_log")
@Schema(description = "导入导出记录")
public class FileTransferLog {

    @Schema(description = "记录 ID")
    @TableId(type = IdType.AUTO)
    private Long id;

    @Schema(description = "动作", allowableValues = {"IMPORT", "EXPORT", "DOWNLOAD"})
    private String action;

    @Schema(description = "业务类型", allowableValues = {"ATTENDANCE", "PENALTY", "OFFLINE_SIGNATURE", "NOTICE_RECIPIENT"})
    private String bizType;

    @Schema(description = "业务 ID: 考勤批次, 线下签字时为考勤明细")
    private Long bizId;

    @Schema(description = "说明")
    private String description;

    @Schema(description = "文件名")
    private String fileName;

    @Schema(description = "字节数")
    private Long fileSize;

    @Schema(description = "内容 SHA-256")
    private String sha256;

    @JsonIgnore
    private String storageKey;

    @Schema(description = "是否成功")
    private Boolean success;

    @Schema(description = "处理行数")
    private Integer rowCount;

    @Schema(description = "失败原因")
    private String errorMessage;

    @Schema(description = "操作人 ID")
    private Long operatorId;

    @Schema(description = "操作人工号")
    private String operatorNo;

    @Schema(description = "操作人姓名")
    private String operatorName;

    @Schema(description = "操作时间")
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @Schema(description = "是否保存了原文件, 可下载")
    public boolean isDownloadable() {
        return storageKey != null;
    }
}
