package com.hrmanager.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "启停用请求")
public class UserStatusRequest {

    @Schema(description = "目标状态", requiredMode = Schema.RequiredMode.REQUIRED, allowableValues = {"ACTIVE", "DISABLED"})
    private String status;
}
