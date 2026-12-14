package com.hrmanager.role.entity;

import com.hrmanager.common.EnableStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("sys_role")
@Schema(description = "角色")
public class SysRole {

    @Schema(description = "角色 ID", accessMode = Schema.AccessMode.READ_ONLY)
    @TableId(type = IdType.AUTO)
    private Long id;
    @Schema(description = "角色编码, 唯一, 创建后不可改")
    private String code;
    @Schema(description = "角色名称")
    private String name;
    @Schema(description = "逗号分隔的菜单权限编码")
    private String permissions;
    @Schema(description = "状态, 新增时固定为 ACTIVE")
    private EnableStatus status;
    @Schema(description = "创建时间", accessMode = Schema.AccessMode.READ_ONLY)
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
