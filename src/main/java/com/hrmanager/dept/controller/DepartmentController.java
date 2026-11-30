package com.hrmanager.dept.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.hrmanager.dept.dto.DepartmentNode;
import com.hrmanager.common.ApiResponse;
import com.hrmanager.dept.entity.SysDepartment;
import com.hrmanager.dept.service.DepartmentService;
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

@Tag(name = "部门管理", description = "需要 admin-dept 权限")
@RestController
@RequestMapping("/api/admin/departments")
@RequiredArgsConstructor
public class DepartmentController {

    private final DepartmentService departmentService;

    @Operation(summary = "部门列表")
    @GetMapping
    public ApiResponse<List<SysDepartment>> list() {
        return ApiResponse.ok(departmentService.list());
    }

    @Operation(summary = "部门树")
    @GetMapping("/tree")
    public ApiResponse<List<DepartmentNode>> tree() {
        return ApiResponse.ok(departmentService.tree());
    }

    @Operation(summary = "新增部门", description = "编码和层级由系统生成, 最多 5 级.")
    @PostMapping
    public ApiResponse<SysDepartment> create(@RequestBody SysDepartment body) {
        return ApiResponse.ok(departmentService.create(body));
    }

    @Operation(summary = "修改部门", description = "仅修改名称和排序号.")
    @PutMapping("/{id}")
    public ApiResponse<SysDepartment> update(
            @Parameter(description = "ID")
            @PathVariable Long id,
            @RequestBody SysDepartment body) {
        return ApiResponse.ok(departmentService.update(id, body));
    }

    @Operation(summary = "删除部门", description = "存在在用员工或子部门时不可删除.")
    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(
            @Parameter(description = "ID")
            @PathVariable Long id) {
        departmentService.delete(id);
        return ApiResponse.ok();
    }
}
