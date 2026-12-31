package com.hrmanager.role.controller;

import com.hrmanager.common.Menus;
import com.hrmanager.common.RequiresPermission;
import javax.servlet.http.HttpServletRequest;
import com.hrmanager.common.SessionUtil;
import com.hrmanager.role.dto.RoleSaveRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.hrmanager.common.ApiResponse;
import com.hrmanager.role.entity.SysRole;
import com.hrmanager.role.service.RoleService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "角色管理", description = "需要 admin-role 权限")
@RequiresPermission(Menus.ADMIN_ROLE)
@RestController
@RequestMapping("/api/internal/admin/roles")
@RequiredArgsConstructor
public class RoleController {

    private final RoleService roleService;

    @Operation(summary = "角色列表")
    @GetMapping
    public ApiResponse<List<SysRole>> list() {
        return ApiResponse.ok(roleService.list());
    }

    @Operation(summary = "新增角色")
    @PostMapping
    public ApiResponse<SysRole> create(@RequestBody RoleSaveRequest body, HttpServletRequest request) {
        return ApiResponse.ok(roleService.create(SessionUtil.current(request), body));
    }

    @Operation(summary = "修改角色", description = "可修改名称, 权限和状态, 编码不可改.")
    @PostMapping("/update")
    public ApiResponse<SysRole> update(
            @Parameter(description = "ID")
            @RequestParam Long id,
            @RequestBody RoleSaveRequest body,
            HttpServletRequest request) {
        return ApiResponse.ok(roleService.update(SessionUtil.current(request), id, body));
    }

    @Operation(summary = "停用角色")
    @PostMapping("/disable")
    public ApiResponse<Void> disable(
            @Parameter(description = "ID")
            @RequestParam Long id,
            HttpServletRequest request) {
        roleService.disable(SessionUtil.current(request), id);
        return ApiResponse.ok();
    }
}
