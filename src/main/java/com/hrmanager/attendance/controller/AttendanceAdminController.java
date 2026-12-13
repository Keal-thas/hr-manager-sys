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
import com.hrmanager.common.LoginUser;
import com.hrmanager.attendance.entity.AttendancePenalty;
import com.hrmanager.attendance.entity.AttendanceRecord;
import com.hrmanager.attendance.entity.UploadMode;
import com.hrmanager.attendance.service.AttendanceBatchService;
import com.hrmanager.attendance.service.AttendanceExcelService;
import com.hrmanager.attendance.service.AttendanceImportService;
import com.hrmanager.attendance.service.AttendanceNotifier;
import com.hrmanager.attendance.service.AttendanceRecordService;
import com.hrmanager.attendance.service.AttendanceSignService;
import com.hrmanager.common.ApiResponse;
import com.hrmanager.common.PageResult;
import com.hrmanager.common.SessionUtil;
import com.hrmanager.integration.transfer.service.TransferBizType;
import com.hrmanager.integration.transfer.service.TransferLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletRequest;
import java.util.List;

@Tag(name = "考勤管理", description = "需要 admin-attendance 权限")
@RestController
@RequestMapping("/api/admin/attendance")
@RequiredArgsConstructor
public class AttendanceAdminController {

    private static final MediaType XLSX = MediaType.parseMediaType(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final AttendanceBatchService batchService;
    private final AttendanceRecordService recordService;
    private final AttendanceImportService importService;
    private final AttendanceSignService signService;
    private final AttendanceNotifier notifier;
    private final AttendanceExcelService excelService;
    private final TransferLogService transferLogService;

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
        return ApiResponse.ok(batchService.pageBatches(page, size, year, month));
    }

    @Operation(summary = "考勤批次详情")
    @GetMapping("/batches/detail")
    public ApiResponse<BatchView> batch(
            @Parameter(description = "ID")
            @RequestParam Long id) {
        return ApiResponse.ok(batchService.view(batchService.getBatch(id)));
    }

    @Operation(summary = "最新考勤批次", description = "没有批次时 data 为空.")
    @GetMapping("/latest")
    public ApiResponse<BatchView> latest() {
        return ApiResponse.ok(batchService.latestView());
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
        LoginUser operator = SessionUtil.current(request);
        String description = year + "年" + month + "月考勤, " + UploadMode.labelOf(mode);
        return ApiResponse.ok(transferLogService.recordImport(operator, TransferBizType.ATTENDANCE, null, description,
                file, () -> importService.upload(year, month, mode, file, operator.getId()),
                (batch, entry) -> {
                    entry.setBizId(batch.getId());
                    entry.setRowCount(batch.getImportedCount());
                }));
    }

    @Operation(summary = "批次考勤明细列表")
    @GetMapping("/batches/records")
    public ApiResponse<PageResult<RecordSummary>> records(
            @Parameter(description = "考勤批次 ID")
            @RequestParam("batchId") Long id,
            @Parameter(description = "页码, 从 1 开始")
            @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "每页条数")
            @RequestParam(defaultValue = "10") int size,
            @Parameter(description = "工号或姓名")
            @RequestParam(required = false) String keyword,
            @Parameter(description = "确认状态", schema = @Schema(allowableValues = {"UNREAD", "READ", "CONFIRMED"}))
            @RequestParam(required = false) String status,
            @Parameter(description = "部门名称, 见批次部门列表")
            @RequestParam(required = false) String departmentName) {
        return ApiResponse.ok(recordService.pageRecords(id, page, size, keyword, status, departmentName));
    }

    @Operation(summary = "批次内的部门名称")
    @GetMapping("/departments")
    public ApiResponse<List<String>> departments(
            @Parameter(description = "考勤批次 ID")
            @RequestParam("batchId") Long id) {
        return ApiResponse.ok(batchService.departmentNames(id));
    }

    @Operation(summary = "考勤明细详情")
    @GetMapping("/records/detail")
    public ApiResponse<RecordDetail> record(
            @Parameter(description = "ID")
            @RequestParam Long id) {
        return ApiResponse.ok(recordService.recordDetail(id));
    }

    @Operation(summary = "上传线下签字文件", description = "仅非最新批次且未确认的记录. 支持图片或 PDF, 不超过 10MB.")
    @PostMapping("/records/offline-signature")
    public ApiResponse<RecordDetail> offlineSignature(
            @Parameter(description = "ID")
            @RequestParam Long id,
            @Parameter(description = "上传文件")
            @RequestParam("file") MultipartFile file,
            HttpServletRequest request) {
        return ApiResponse.ok(transferLogService.recordImport(SessionUtil.current(request),
                TransferBizType.OFFLINE_SIGNATURE, id, "考勤明细 " + id + " 线下签字", file,
                () -> signService.offlineSignature(id, file),
                (record, entry) -> entry.setDescription(record.getBatchYear() + "年" + record.getBatchMonth()
                        + "月线下签字, 工号 " + record.getEmployeeNo())));
    }

    @Operation(summary = "发送考勤提醒", description = "仅最新批次. ATTENDANCE 提醒未确认员工, ABNORMAL 提醒有异常且未读的员工.")
    @PostMapping("/batches/remind")
    public ApiResponse<CountResult> remind(
            @Parameter(description = "ID")
            @RequestParam Long id,
            @Parameter(description = "提醒类型", schema = @Schema(allowableValues = {"ATTENDANCE", "ABNORMAL"}))
            @RequestParam(defaultValue = "ATTENDANCE") String type) {
        int count = notifier.remind(id, type);
        return ApiResponse.ok(new CountResult(count));
    }

    @Operation(summary = "上传异常处罚清单", description = "Excel 文件, 不超过 10MB.")
    @PostMapping("/batches/penalties/upload")
    public ApiResponse<CountResult> penalties(
            @Parameter(description = "考勤批次 ID")
            @RequestParam("batchId") Long id,
            @Parameter(description = "上传文件")
            @RequestParam("file") MultipartFile file,
            HttpServletRequest request) {
        int count = transferLogService.recordImport(SessionUtil.current(request), TransferBizType.PENALTY, id,
                batchService.batchLabel(id) + "异常清单", file, () -> importService.uploadPenalties(id, file),
                (rows, entry) -> entry.setRowCount(rows));
        return ApiResponse.ok(new CountResult(count));
    }

    @Operation(summary = "异常处罚明细列表")
    @GetMapping("/batches/penalties")
    public ApiResponse<PageResult<PenaltyView>> penalties(
            @Parameter(description = "考勤批次 ID")
            @RequestParam("batchId") Long id,
            @Parameter(description = "页码, 从 1 开始")
            @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "每页条数")
            @RequestParam(defaultValue = "10") int size,
            @Parameter(description = "工号, 姓名或处罚编号")
            @RequestParam(required = false) String keyword) {
        return ApiResponse.ok(recordService.pagePenalties(id, page, size, keyword));
    }

    @Operation(summary = "导出批次考勤 Excel")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "xlsx 文件",
            content = @Content(mediaType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                    schema = @Schema(type = "string", format = "binary")))
    @GetMapping("/batches/export")
    public ResponseEntity<byte[]> export(
            @Parameter(description = "ID")
            @RequestParam Long id,
            HttpServletRequest request) {
        String fileName = "attendance-" + id + ".xlsx";
        byte[] data = transferLogService.recordExport(SessionUtil.current(request), TransferBizType.ATTENDANCE, id,
                batchService.batchLabel(id) + "考勤清单", fileName, () -> recordService.export(id));
        return download(data, fileName);
    }

    @Operation(summary = "下载考勤导入模板")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "xlsx 文件",
            content = @Content(mediaType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                    schema = @Schema(type = "string", format = "binary")))
    @GetMapping("/template")
    public ResponseEntity<byte[]> template() {
        return download(excelService.template(), "attendance-template.xlsx");
    }

    @Operation(summary = "下载异常清单导入模板")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "xlsx 文件",
            content = @Content(mediaType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                    schema = @Schema(type = "string", format = "binary")))
    @GetMapping("/penalty-template")
    public ResponseEntity<byte[]> penaltyTemplate() {
        return download(excelService.penaltyTemplate(), "penalty-template.xlsx");
    }

    private ResponseEntity<byte[]> download(byte[] data, String filename) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(XLSX)
                .body(data);
    }
}
