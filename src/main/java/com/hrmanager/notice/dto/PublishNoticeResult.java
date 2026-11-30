package com.hrmanager.notice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "发布通知结果")
public class PublishNoticeResult {

    @Schema(description = "通知 ID")
    private Long id;

    @Schema(description = "接收人数")
    private int targetCount;
}
