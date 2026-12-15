package com.hrmanager.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "企业微信小程序登录请求")
public class WeComLoginRequest {

    @Schema(description = "企业微信授权 code", requiredMode = Schema.RequiredMode.REQUIRED)
    private String code;

    @Schema(description = "code 的来源: 为 true 是网页授权 (H5) 跳转带回的, 否则是小程序 wx.qy.login 返回的")
    private boolean oauth;
}
