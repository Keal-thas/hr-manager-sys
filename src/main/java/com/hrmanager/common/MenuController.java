package com.hrmanager.common;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.util.List;

@Tag(name = "菜单与健康检查", description = "当前用户菜单, 权限菜单清单和存活检查")
@RestController
@RequestMapping("/api")
public class MenuController {

    @Operation(summary = "当前用户可见菜单树")
    @GetMapping("/internal/menus")
    public ApiResponse<List<MenuItem>> menus(HttpServletRequest request) {
        return ApiResponse.ok(Menus.forPermissions(SessionUtil.current(request).getPermissions()));
    }

    @Operation(summary = "全部菜单树", description = "用于角色授权, 需要 admin-role 权限.")
    @RequiresPermission(Menus.ADMIN_ROLE)
    @GetMapping("/internal/admin/menus")
    public ApiResponse<List<MenuItem>> allMenus() {
        return ApiResponse.ok(Menus.ALL);
    }

    @Operation(summary = "健康检查")
    @SecurityRequirements
    @GetMapping("/health")
    public ApiResponse<String> health() {
        return ApiResponse.ok("UP");
    }
}
