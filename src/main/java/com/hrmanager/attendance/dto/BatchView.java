package com.hrmanager.attendance.dto;

import com.hrmanager.common.PublishStatus;
import com.hrmanager.attendance.entity.UploadMode;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Schema(description = "考勤批次")
public class BatchView {

    @Schema(description = "批次 ID")
    private Long id;

    @Schema(description = "考勤年份")
    private Integer batchYear;

    @Schema(description = "考勤月份")
    private Integer batchMonth;

    @Schema(description = "批次状态")
    private PublishStatus status;

    @Schema(description = "最近一次上传方式")
    private UploadMode uploadMode;

    @Schema(description = "是否最新批次")
    private Boolean latest;

    @Schema(description = "创建时间")
    private LocalDateTime createdAt;

    @Schema(description = "发布时间")
    private LocalDateTime publishedAt;

    @Schema(description = "本次导入行数, 仅上传接口返回")
    private Integer importedCount;

    @Schema(description = "总人数")
    private long recordCount;

    @Schema(description = "已确认人数")
    private long confirmedCount;

    @Schema(description = "已读未确认人数")
    private long readCount;

    @Schema(description = "未读人数")
    private long unreadCount;
}
