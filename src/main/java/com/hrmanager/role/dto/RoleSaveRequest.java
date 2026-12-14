package com.hrmanager.role.dto;

import com.hrmanager.common.EnableStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/** 新增和修改角色的请求. */
@Data
public class RoleSaveRequest {

    @Schema(description = "角色编码, 唯一, 创建后不可改")
    private String code;

    @Schema(description = "角色名称")
    private String name;

    @Schema(description = "逗号分隔的菜单权限编码")
    private String permissions;

    @Schema(description = "状态, 仅修改时生效")
    private EnableStatus status;
}
