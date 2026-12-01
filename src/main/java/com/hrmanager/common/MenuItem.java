package com.hrmanager.common;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
@AllArgsConstructor
@Schema(description = "菜单节点")
public class MenuItem {

    @Schema(description = "菜单编码, 叶子节点的编码同时是权限编码", example = "admin-user")
    private String code;

    @Schema(description = "菜单名称", example = "用户管理")
    private String name;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @Schema(description = "子菜单, 仅分组节点返回")
    private List<MenuItem> children;
}
