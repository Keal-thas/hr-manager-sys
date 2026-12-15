package com.hrmanager.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "企业微信小程序登录请求")
public class WeComLoginRequest {

    @Schema(description = "wx.qy.login 返回的 code", requiredMode = Schema.RequiredMode.REQUIRED)
    private String code;
}
