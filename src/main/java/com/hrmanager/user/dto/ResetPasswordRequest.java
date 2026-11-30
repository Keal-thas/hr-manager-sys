package com.hrmanager.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "重置密码请求")
public class ResetPasswordRequest {

    @Schema(description = "新密码, 不传时使用系统默认初始密码")
    private String newPassword;
}
