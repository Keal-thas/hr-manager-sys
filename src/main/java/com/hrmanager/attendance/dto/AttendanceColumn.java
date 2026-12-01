package com.hrmanager.attendance.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
@Schema(description = "考勤或处罚的一列")
public class AttendanceColumn {

    @Schema(description = "data 中的键", example = "福利假天数合计-FL")
    private String key;

    @Schema(description = "需求文档中的列名", example = "福利假天数合计（不含病假、工伤假、妇女节假、年休假）")
    private String title;

    @Schema(description = "列代号", example = "FL")
    private String code;

    @Schema(description = "分组名, 区分同名列", example = "一级处罚")
    private String group;
}
