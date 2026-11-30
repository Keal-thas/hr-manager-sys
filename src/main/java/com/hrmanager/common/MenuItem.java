package com.hrmanager.common;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
@Schema(description = "菜单项")
public class MenuItem {

    @Schema(description = "菜单编码, 同时是权限编码", example = "admin-user")
    private String code;

    @Schema(description = "菜单名称", example = "用户管理")
    private String name;
}
