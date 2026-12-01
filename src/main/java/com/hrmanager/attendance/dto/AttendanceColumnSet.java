package com.hrmanager.attendance.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
@AllArgsConstructor
@Schema(description = "考勤和处罚的列定义, 按展示顺序")
public class AttendanceColumnSet {

    @Schema(description = "考勤清单列")
    private List<AttendanceColumn> attendance;

    @Schema(description = "处罚明细列")
    private List<AttendanceColumn> penalty;
}
