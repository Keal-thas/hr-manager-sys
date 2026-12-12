package com.hrmanager.dept.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("sys_department")
@Schema(description = "部门")
public class SysDepartment {

    @Schema(description = "部门 ID", accessMode = Schema.AccessMode.READ_ONLY)
    @TableId(type = IdType.AUTO)
    private Long id;
    @Schema(description = "部门编码, 系统生成", accessMode = Schema.AccessMode.READ_ONLY)
    private String code;
    @Schema(description = "部门名称, 同级唯一")
    private String name;
    @Schema(description = "上级部门 ID, 顶级不传, 创建后不可改")
    private Long parentId;
    @Schema(description = "层级, 系统计算", accessMode = Schema.AccessMode.READ_ONLY)
    private Integer level;
    @Schema(description = "状态", accessMode = Schema.AccessMode.READ_ONLY, allowableValues = {"ACTIVE", "DELETED"})
    private String status;
    @Schema(description = "排序号")
    private Integer sort;
    @Schema(description = "创建时间", accessMode = Schema.AccessMode.READ_ONLY)
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
    @Schema(description = "更新时间", accessMode = Schema.AccessMode.READ_ONLY)
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
