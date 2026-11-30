package com.hrmanager.attendance.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "考勤签字确认请求")
public class ConfirmRequest {

    @Schema(description = "手写签名图片 (Data URL)", requiredMode = Schema.RequiredMode.REQUIRED)
    private String signatureImage;

    @Schema(description = "是否同意考勤内容, 必须为 true", requiredMode = Schema.RequiredMode.REQUIRED)
    private boolean agree;
}
