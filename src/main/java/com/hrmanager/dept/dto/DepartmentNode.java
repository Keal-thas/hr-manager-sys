package com.hrmanager.dept.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
@Schema(description = "部门树节点")
public class DepartmentNode {

    @Schema(description = "部门 ID")
    private Long id;

    @Schema(description = "部门编码")
    private String code;

    @Schema(description = "部门名称")
    private String name;

    @Schema(description = "上级部门 ID, 顶级为空")
    private Long parentId;

    @Schema(description = "层级, 最多 5 级")
    private Integer level;

    @Schema(description = "排序号")
    private Integer sort;

    @Schema(description = "子部门")
    private List<DepartmentNode> children = new ArrayList<>();
}
