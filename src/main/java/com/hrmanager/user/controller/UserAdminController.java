package com.hrmanager.user.controller;

import com.hrmanager.common.Menus;
import com.hrmanager.common.RequiresPermission;
import com.hrmanager.user.dto.UserSaveRequest;
import com.hrmanager.common.EnableStatus;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.hrmanager.user.dto.ResetPasswordRequest;
import com.hrmanager.user.dto.UserDetail;
import com.hrmanager.user.dto.UserStatusRequest;
import com.hrmanager.common.ApiResponse;
import com.hrmanager.common.PageResult;
import com.hrmanager.common.Req;
import com.hrmanager.user.service.UserService;
import lombok.RequiredArgsConstructor;
import java.util.List;
import javax.servlet.http.HttpServletRequest;
import com.hrmanager.common.SessionUtil;
import com.hrmanager.role.entity.SysRole;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;


@Tag(name = "用户管理", description = "需要 admin-user 权限")
@RequiresPermission(Menus.ADMIN_USER)
@RestController
@RequestMapping("/api/internal/admin/users")
@RequiredArgsConstructor
public class UserAdminController {

    private final UserService userService;

    @Operation(summary = "用户列表")
    @GetMapping
    public ApiResponse<PageResult<UserDetail>> page(
            @Parameter(description = "页码, 从 1 开始")
            @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "每页条数")
            @RequestParam(defaultValue = "10") int size,
            @Parameter(description = "工号, 姓名或手机号")
            @RequestParam(required = false) String keyword,
            @Parameter(description = "部门 ID")
            @RequestParam(required = false) Long departmentId,
            @Parameter(description = "角色 ID")
            @RequestParam(required = false) Long roleId,
            @Parameter(description = "用户状态")
            @RequestParam(required = false) EnableStatus status) {
        return ApiResponse.ok(userService.page(page, size, keyword, departmentId, roleId, status));
    }

    @Operation(summary = "可分配的角色", description = "启用且权限不超过当前操作人.")
    @GetMapping("/roles")
    public ApiResponse<List<SysRole>> roles(HttpServletRequest request) {
        return ApiResponse.ok(userService.assignableRoles(SessionUtil.current(request)));
    }

    @Operation(summary = "用户详情")
    @GetMapping("/detail")
    public ApiResponse<UserDetail> detail(
            @Parameter(description = "ID")
            @RequestParam Long id) {
        return ApiResponse.ok(userService.view(id));
    }

    @Operation(summary = "新增用户", description = "不传密码时使用系统默认初始密码, 首次登录须修改.")
    @PostMapping
    public ApiResponse<UserDetail> create(@RequestBody UserSaveRequest body, HttpServletRequest request) {
        return ApiResponse.ok(userService.view(userService.create(SessionUtil.current(request), body)));
    }

    @Operation(summary = "修改用户", description = "工号不可改. 手机号, 邮箱和企业微信 UserID 整体覆盖.")
    @PostMapping("/update")
    public ApiResponse<UserDetail> update(
            @Parameter(description = "ID")
            @RequestParam Long id,
            @RequestBody UserSaveRequest body,
            HttpServletRequest request) {
        return ApiResponse.ok(userService.view(userService.update(SessionUtil.current(request), id, body)));
    }

    @Operation(summary = "重置密码", description = "重置后首次登录须修改密码.")
    @PostMapping("/reset-password")
    public ApiResponse<Void> resetPassword(
            @Parameter(description = "ID")
            @RequestParam Long id,
            @RequestBody(required = false) ResetPasswordRequest body,
            HttpServletRequest request) {
        userService.resetPassword(SessionUtil.current(request), id,
                body == null ? null : Req.trim(body.getNewPassword()));
        return ApiResponse.ok();
    }

    @Operation(summary = "启停用用户")
    @PostMapping("/status")
    public ApiResponse<Void> status(
            @Parameter(description = "ID")
            @RequestParam Long id,
            @RequestBody UserStatusRequest body,
            HttpServletRequest request) {
        userService.setStatus(SessionUtil.current(request), id, body.getStatus());
        return ApiResponse.ok();
    }
}
