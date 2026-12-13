package com.hrmanager.attendance.dto;

import com.hrmanager.attendance.entity.AttendanceStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.Map;

@Data
@Schema(description = "考勤明细概要")
public class RecordSummary {

    @Schema(description = "明细 ID")
    private Long id;

    @Schema(description = "批次 ID")
    private Long batchId;

    @Schema(description = "工号")
    private String employeeNo;

    @Schema(description = "姓名")
    private String name;

    @Schema(description = "部门名称")
    private String departmentName;

    @Schema(description = "确认状态")
    private AttendanceStatus status;

    @Schema(description = "签字时间")
    private LocalDateTime signatureTime;

    @Schema(description = "是否同意考勤内容")
    private Boolean agree;

    @Schema(description = "考勤数据, 键见考勤列定义接口")
    private Map<String, Object> data;
}
