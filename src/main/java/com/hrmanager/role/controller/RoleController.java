package com.hrmanager.role.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.hrmanager.common.ApiResponse;
import com.hrmanager.role.entity.SysRole;
import com.hrmanager.role.service.RoleService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "角色管理", description = "需要 admin-role 权限")
@RestController
@RequestMapping("/api/admin/roles")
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
    public ApiResponse<SysRole> create(@RequestBody SysRole body) {
        return ApiResponse.ok(roleService.create(body));
    }

    @Operation(summary = "修改角色", description = "可修改名称, 权限和状态, 编码不可改.")
    @PutMapping("/{id}")
    public ApiResponse<SysRole> update(
            @Parameter(description = "ID")
            @PathVariable Long id,
            @RequestBody SysRole body) {
        return ApiResponse.ok(roleService.update(id, body));
    }

    @Operation(summary = "停用角色")
    @DeleteMapping("/{id}")
    public ApiResponse<Void> disable(
            @Parameter(description = "ID")
            @PathVariable Long id) {
        roleService.disable(id);
        return ApiResponse.ok();
    }
}
