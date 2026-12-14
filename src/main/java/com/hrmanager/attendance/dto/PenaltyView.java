package com.hrmanager.attendance.dto;

import com.hrmanager.attendance.entity.PenaltyImportType;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.Map;

@Data
@Schema(description = "异常处罚明细")
public class PenaltyView {

    @Schema(description = "处罚 ID")
    private Long id;

    @Schema(description = "批次 ID")
    private Long batchId;

    @Schema(description = "导入类型")
    private PenaltyImportType importType;

    @Schema(description = "处罚编号")
    private String code;

    @Schema(description = "工号")
    private String employeeNo;

    @Schema(description = "姓名")
    private String name;

    @Schema(description = "部门名称")
    private String departmentName;

    @Schema(description = "创建时间")
    private LocalDateTime createdAt;

    @Schema(description = "处罚数据, 键为 Excel 模板的中文表头, 见 docs/FIELD-CONTRACT.md")
    private Map<String, Object> data;
}
