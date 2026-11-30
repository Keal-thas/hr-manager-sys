package com.hrmanager.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "用户详情")
public class UserDetail extends UserBrief {

    @Schema(description = "企业微信 UserID")
    private String wecomUserId;

    @Schema(description = "创建时间")
    private LocalDateTime createdAt;
}
