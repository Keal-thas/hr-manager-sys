package com.hrmanager.user.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("sys_user")
@Schema(description = "用户")
public class SysUser {

    @Schema(description = "用户 ID", accessMode = Schema.AccessMode.READ_ONLY)
    @TableId(type = IdType.AUTO)
    private Long id;
    @Schema(description = "工号, 数字, 创建后不可改")
    private String employeeNo;

    @Schema(description = "初始密码, 仅新增时生效")
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String password;

    @Schema(hidden = true)
    @JsonIgnore
    private String initialPassword;

    @Schema(description = "姓名")
    private String name;
    @Schema(description = "手机号, 11 位数字")
    private String phone;
    @Schema(description = "邮箱, 须为 @bydpcic.com")
    private String email;
    @Schema(description = "企业微信 UserID")
    private String wecomUserId;
    @Schema(description = "部门 ID")
    private Long departmentId;
    @Schema(description = "角色 ID")
    private Long roleId;
    @Schema(description = "状态, 新增时固定为 ACTIVE", allowableValues = {"ACTIVE", "DISABLED"})
    private String status;
    @Schema(hidden = true)
    private Boolean mustChangePassword;
    @Schema(hidden = true)
    private Integer failedAttempts;
    /** 解锁时要写回 NULL, 而 updateById 默认跳过 null 字段. */
    @Schema(hidden = true)
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private LocalDateTime lockedUntil;
    /** 登录时记进会话, 不一致即失效. 只由 {@code SysUserMapper.revokeSessions} 修改, 整行更新不会把它写回旧值. */
    @Schema(hidden = true)
    @JsonIgnore
    @TableField(updateStrategy = FieldStrategy.NEVER)
    private Integer sessionVersion;
    @Schema(description = "创建时间", accessMode = Schema.AccessMode.READ_ONLY)
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
    @Schema(description = "更新时间", accessMode = Schema.AccessMode.READ_ONLY)
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
