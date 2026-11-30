package com.hrmanager.attendance.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.hrmanager.attendance.dto.BatchView;
import com.hrmanager.attendance.dto.PenaltyView;
import com.hrmanager.attendance.dto.RecordDetail;
import com.hrmanager.attendance.dto.RecordSummary;
import com.hrmanager.common.CountResult;
import com.hrmanager.attendance.entity.AttendanceBatch;
import com.hrmanager.attendance.entity.AttendancePenalty;
import com.hrmanager.attendance.entity.AttendanceRecord;
import com.hrmanager.attendance.service.AttendanceService;
import com.hrmanager.common.ApiResponse;
import com.hrmanager.common.PageResult;
import com.hrmanager.common.SessionUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletRequest;

@Tag(name = "考勤管理", description = "需要 admin-attendance 权限")
@RestController
@RequestMapping("/api/admin/attendance")
@RequiredArgsConstructor
public class AttendanceAdminController {

    private static final MediaType XLSX = MediaType.parseMediaType(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final AttendanceService attendanceService;

    @Operation(summary = "考勤批次列表")
    @GetMapping("/batches")
    public ApiResponse<PageResult<BatchView>> batches(
            @Parameter(description = "页码, 从 1 开始")
            @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "每页条数")
            @RequestParam(defaultValue = "10") int size,
            @Parameter(description = "考勤年份")
            @RequestParam(required = false) Integer year,
            @Parameter(description = "考勤月份, 1 到 12")
            @RequestParam(required = false) Integer month) {
        return ApiResponse.ok(attendanceService.pageBatches(page, size, year, month));
    }

    @Operation(summary = "考勤批次详情")
    @GetMapping("/batches/{id}")
    public ApiResponse<BatchView> batch(
            @Parameter(description = "ID")
            @PathVariable Long id) {
        return ApiResponse.ok(attendanceService.batchView(attendanceService.getBatch(id)));
    }

    @Operation(summary = "最新考勤批次", description = "没有批次时 data 为空.")
    @GetMapping("/latest")
    public ApiResponse<BatchView> latest() {
        AttendanceBatch batch = attendanceService.latestBatch();
        return ApiResponse.ok(batch == null ? null : attendanceService.batchView(batch));
    }

    @Operation(summary = "上传考勤清单", description = "Excel 文件, 不超过 10MB. NEW 新增, OVERWRITE 覆盖 (仅最新批次), INCREMENTAL 增量.")
    @PostMapping("/upload")
    public ApiResponse<BatchView> upload(
            @Parameter(description = "考勤年份")
            @RequestParam int year,
            @Parameter(description = "考勤月份, 1 到 12")
            @RequestParam int month,
            @Parameter(description = "上传方式", schema = @Schema(allowableValues = {"NEW", "OVERWRITE", "INCREMENTAL"}))
            @RequestParam(defaultValue = "NEW") String mode,
            @Parameter(description = "上传文件")
            @RequestParam("file") MultipartFile file,
            HttpServletRequest request) {
        return ApiResponse.ok(attendanceService.upload(year, month, mode, file, SessionUtil.current(request).getId()));
    }

    @Operation(summary = "批次考勤明细列表")
    @GetMapping("/batches/{id}/records")
    public ApiResponse<PageResult<RecordSummary>> records(
            @Parameter(description = "ID")
            @PathVariable Long id,
            @Parameter(description = "页码, 从 1 开始")
            @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "每页条数")
            @RequestParam(defaultValue = "10") int size,
            @Parameter(description = "工号或姓名")
            @RequestParam(required = false) String keyword,
            @Parameter(description = "确认状态", schema = @Schema(allowableValues = {"UNREAD", "READ", "CONFIRMED"}))
            @RequestParam(required = false) String status) {
        return ApiResponse.ok(attendanceService.pageRecords(id, page, size, keyword, status));
    }

    @Operation(summary = "考勤明细详情")
    @GetMapping("/records/{id}")
    public ApiResponse<RecordDetail> record(
            @Parameter(description = "ID")
            @PathVariable Long id) {
        return ApiResponse.ok(attendanceService.recordDetail(id));
    }

    @Operation(summary = "上传线下签字文件", description = "仅非最新批次且未确认的记录. 支持图片或 PDF, 不超过 10MB.")
    @PostMapping("/records/{id}/offline-signature")
    public ApiResponse<RecordDetail> offlineSignature(
            @Parameter(description = "ID")
            @PathVariable Long id,
            @Parameter(description = "上传文件")
            @RequestParam("file") MultipartFile file) {
        return ApiResponse.ok(attendanceService.offlineSignature(id, file));
    }

    @Operation(summary = "发送考勤提醒", description = "仅最新批次. ATTENDANCE 提醒未确认员工, ABNORMAL 提醒有异常且未读的员工.")
    @PostMapping("/batches/{id}/remind")
    public ApiResponse<CountResult> remind(
            @Parameter(description = "ID")
            @PathVariable Long id,
            @Parameter(description = "提醒类型", schema = @Schema(allowableValues = {"ATTENDANCE", "ABNORMAL"}))
            @RequestParam(defaultValue = "ATTENDANCE") String type) {
        int count = attendanceService.remind(id, type);
        return ApiResponse.ok(new CountResult(count));
    }

    @Operation(summary = "上传异常处罚清单", description = "Excel 文件, 不超过 10MB.")
    @PostMapping("/batches/{id}/penalties/upload")
    public ApiResponse<CountResult> penalties(
            @Parameter(description = "ID")
            @PathVariable Long id,
            @Parameter(description = "上传文件")
            @RequestParam("file") MultipartFile file) {
        int count = attendanceService.uploadPenalties(id, file);
        return ApiResponse.ok(new CountResult(count));
    }

    @Operation(summary = "异常处罚明细列表")
    @GetMapping("/batches/{id}/penalties")
    public ApiResponse<PageResult<PenaltyView>> penalties(
            @Parameter(description = "ID")
            @PathVariable Long id,
            @Parameter(description = "页码, 从 1 开始")
            @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "每页条数")
            @RequestParam(defaultValue = "10") int size,
            @Parameter(description = "工号, 姓名或处罚编号")
            @RequestParam(required = false) String keyword) {
        return ApiResponse.ok(attendanceService.pagePenalties(id, page, size, keyword));
    }

    @Operation(summary = "导出批次考勤 Excel")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "xlsx 文件",
            content = @Content(mediaType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                    schema = @Schema(type = "string", format = "binary")))
    @GetMapping("/batches/{id}/export")
    public ResponseEntity<byte[]> export(
            @Parameter(description = "ID")
            @PathVariable Long id) {
        return download(attendanceService.export(id), "attendance-" + id + ".xlsx");
    }

    @Operation(summary = "下载考勤导入模板")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "xlsx 文件",
            content = @Content(mediaType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                    schema = @Schema(type = "string", format = "binary")))
    @GetMapping("/template")
    public ResponseEntity<byte[]> template() {
        return download(attendanceService.template(), "attendance-template.xlsx");
    }

    @Operation(summary = "下载异常清单导入模板")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "xlsx 文件",
            content = @Content(mediaType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                    schema = @Schema(type = "string", format = "binary")))
    @GetMapping("/penalty-template")
    public ResponseEntity<byte[]> penaltyTemplate() {
        return download(attendanceService.penaltyTemplate(), "penalty-template.xlsx");
    }

    private ResponseEntity<byte[]> download(byte[] data, String filename) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(XLSX)
                .body(data);
    }
}
