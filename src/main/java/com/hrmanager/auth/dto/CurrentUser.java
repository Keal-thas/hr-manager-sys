package com.hrmanager.auth.dto;

import com.hrmanager.common.MenuItem;
import com.hrmanager.user.dto.UserBrief;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;
import java.util.Set;

@Data
@Schema(description = "当前登录用户")
public class CurrentUser {

    @Schema(description = "用户信息")
    private UserBrief user;

    @Schema(description = "权限编码")
    private Set<String> permissions;

    @Schema(description = "是否必须先修改初始密码")
    private boolean mustChangePassword;

    @Schema(description = "员工端我的考勤是否允许选择年月查询")
    private boolean attendanceMonthSelectable;

    @Schema(description = "可见菜单")
    private List<MenuItem> menus;
}
