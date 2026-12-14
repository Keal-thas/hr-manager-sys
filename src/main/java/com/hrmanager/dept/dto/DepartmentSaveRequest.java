package com.hrmanager.dept.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/** 新增和修改部门的请求. */
@Data
public class DepartmentSaveRequest {

    @Schema(description = "部门名称, 同级唯一")
    private String name;

    @Schema(description = "上级部门 ID, 顶级不传, 仅新增时生效")
    private Long parentId;

    @Schema(description = "排序号")
    private Integer sort;
}
