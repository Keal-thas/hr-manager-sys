package com.hrmanager.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "登录结果")
public class LoginResult extends CurrentUser {

    @Schema(description = "角色编码, 未分配角色时为空")
    private String roleCode;
}
