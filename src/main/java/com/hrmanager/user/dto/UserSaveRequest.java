package com.hrmanager.user.dto;

import com.hrmanager.common.EnableStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/** 新增和修改用户的请求. */
@Data
public class UserSaveRequest {

    @Schema(description = "工号, 数字, 创建后不可改")
    private String employeeNo;

    @Schema(description = "初始密码, 仅新增时生效, 不传用默认值")
    private String password;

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

    @Schema(description = "状态, 仅修改时生效")
    private EnableStatus status;
}
