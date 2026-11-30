package com.hrmanager.attendance.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;
import java.util.Map;

@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "考勤明细详情")
public class RecordDetail extends RecordSummary {

    @Schema(description = "考勤年份")
    private Integer batchYear;

    @Schema(description = "考勤月份")
    private Integer batchMonth;

    @Schema(description = "考勤数据, 键为 Excel 模板的中文表头, 见 docs/FIELD-CONTRACT.md")
    private Map<String, Object> data;

    @Schema(description = "本人该批次的异常处罚明细")
    private List<PenaltyView> penalties;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @Schema(description = "签字文件 (Data URL), 仅详情类接口在已签字时返回")
    private String signatureImage;
}
