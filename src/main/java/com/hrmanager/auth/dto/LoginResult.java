package com.hrmanager.auth.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.hrmanager.common.LoginUser;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "登录结果")
public class LoginResult extends CurrentUser {

    @Schema(description = "角色编码, 未分配角色时为空")
    private String roleCode;

    /** 写进会话的身份, 不返回给前端. */
    @JsonIgnore
    private LoginUser loginUser;
}
