package com.hrmanager.user.dto;

import com.hrmanager.common.EnableStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "用户基本信息")
public class UserBrief {

    @Schema(description = "用户 ID")
    private Long id;

    @Schema(description = "工号")
    private String employeeNo;

    @Schema(description = "姓名")
    private String name;

    @Schema(description = "手机号")
    private String phone;

    @Schema(description = "邮箱")
    private String email;

    @Schema(description = "部门 ID")
    private Long departmentId;

    @Schema(description = "部门名称")
    private String departmentName;

    @Schema(description = "角色 ID")
    private Long roleId;

    @Schema(description = "角色名称")
    private String roleName;

    @Schema(description = "状态")
    private EnableStatus status;

    @Schema(description = "是否必须先修改初始密码")
    private Boolean mustChangePassword;
}
