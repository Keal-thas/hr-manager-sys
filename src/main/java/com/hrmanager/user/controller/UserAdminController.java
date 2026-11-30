package com.hrmanager.user.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.hrmanager.user.dto.ResetPasswordRequest;
import com.hrmanager.user.dto.UserDetail;
import com.hrmanager.user.dto.UserStatusRequest;
import com.hrmanager.common.ApiResponse;
import com.hrmanager.common.PageResult;
import com.hrmanager.common.Req;
import com.hrmanager.user.entity.SysUser;
import com.hrmanager.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;


@Tag(name = "用户管理", description = "需要 admin-user 权限")
@RestController
@RequestMapping("/api/admin/users")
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
            @Parameter(description = "用户状态", schema = @Schema(allowableValues = {"ACTIVE", "DISABLED"}))
            @RequestParam(required = false) String status) {
        return ApiResponse.ok(userService.page(page, size, keyword, departmentId, roleId, status));
    }

    @Operation(summary = "用户详情")
    @GetMapping("/{id}")
    public ApiResponse<UserDetail> detail(
            @Parameter(description = "ID")
            @PathVariable Long id) {
        return ApiResponse.ok(userService.view(id));
    }

    @Operation(summary = "新增用户", description = "不传密码时使用系统默认初始密码, 首次登录须修改.")
    @PostMapping
    public ApiResponse<UserDetail> create(@RequestBody SysUser body) {
        return ApiResponse.ok(userService.view(userService.create(body)));
    }

    @Operation(summary = "修改用户", description = "工号不可改. 手机号, 邮箱和企业微信 UserID 整体覆盖.")
    @PutMapping("/{id}")
    public ApiResponse<UserDetail> update(
            @Parameter(description = "ID")
            @PathVariable Long id,
            @RequestBody SysUser body) {
        return ApiResponse.ok(userService.view(userService.update(id, body)));
    }

    @Operation(summary = "重置密码", description = "重置后首次登录须修改密码.")
    @PostMapping("/{id}/reset-password")
    public ApiResponse<Void> resetPassword(
            @Parameter(description = "ID")
            @PathVariable Long id,
            @RequestBody(required = false) ResetPasswordRequest body) {
        userService.resetPassword(id, body == null ? null : Req.trim(body.getNewPassword()));
        return ApiResponse.ok();
    }

    @Operation(summary = "启停用用户")
    @PostMapping("/{id}/status")
    public ApiResponse<Void> status(
            @Parameter(description = "ID")
            @PathVariable Long id,
            @RequestBody UserStatusRequest body) {
        userService.setStatus(id, Req.trim(body.getStatus()));
        return ApiResponse.ok();
    }
}
