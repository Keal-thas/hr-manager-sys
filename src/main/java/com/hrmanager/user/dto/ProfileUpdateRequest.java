package com.hrmanager.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "个人联系方式修改请求, 两项整体覆盖, 不传即清空")
public class ProfileUpdateRequest {

    @Schema(description = "手机号, 11 位数字")
    private String phone;

    @Schema(description = "邮箱, 须为 @bydpcic.com")
    private String email;
}
