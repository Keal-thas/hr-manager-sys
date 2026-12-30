package com.hrmanager.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "外网登录选项")
public class ExternalLoginOptions {

    @Schema(description = "是否允许外网工号密码登录, 默认关闭")
    private boolean passwordLoginEnabled;
}
