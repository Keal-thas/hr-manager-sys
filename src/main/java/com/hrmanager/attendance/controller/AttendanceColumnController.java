package com.hrmanager.attendance.controller;

import com.hrmanager.attendance.dto.AttendanceColumnSet;
import com.hrmanager.attendance.excel.AttendanceField;
import com.hrmanager.attendance.excel.PenaltyField;
import com.hrmanager.common.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "考勤列定义", description = "登录即可访问")
@RestController
@RequestMapping("/api/external/attendance/columns")
public class AttendanceColumnController {

    @Operation(summary = "考勤和处罚列定义")
    @GetMapping
    public ApiResponse<AttendanceColumnSet> columns() {
        return ApiResponse.ok(new AttendanceColumnSet(AttendanceField.columns(), PenaltyField.columns()));
    }
}
