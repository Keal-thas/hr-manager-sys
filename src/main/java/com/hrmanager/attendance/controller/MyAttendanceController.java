package com.hrmanager.attendance.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.hrmanager.attendance.dto.ConfirmRequest;
import com.hrmanager.attendance.dto.RecordDetail;
import com.hrmanager.attendance.service.AttendanceRecordService;
import com.hrmanager.attendance.service.AttendanceSignService;
import com.hrmanager.common.ApiResponse;
import com.hrmanager.common.PageResult;
import com.hrmanager.common.Req;
import com.hrmanager.common.SessionUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;

@Tag(name = "我的考勤", description = "员工查看和签字确认本人考勤")
@RestController
@RequestMapping("/api/external/my/attendance")
@RequiredArgsConstructor
public class MyAttendanceController {

    private final AttendanceRecordService recordService;
    private final AttendanceSignService signService;

    @Operation(summary = "本人考勤", description = "year 和 month 都传时查指定月份, 否则查最新批次. 没有数据时 data 为空.")
    @GetMapping("/current")
    public ApiResponse<RecordDetail> current(
            @Parameter(description = "考勤年份")
            @RequestParam(required = false) Integer year,
            @Parameter(description = "考勤月份, 1 到 12")
            @RequestParam(required = false) Integer month,
            HttpServletRequest request) {
        return ApiResponse.ok(recordService.myCurrent(SessionUtil.current(request).getId(), year, month));
    }

    @Operation(summary = "本人历史考勤")
    @GetMapping("/history")
    public ApiResponse<PageResult<RecordDetail>> history(
            @Parameter(description = "页码, 从 1 开始")
            @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "每页条数")
            @RequestParam(defaultValue = "10") int size,
            HttpServletRequest request) {
        return ApiResponse.ok(recordService.myHistory(SessionUtil.current(request).getId(), page, size));
    }

    @Operation(summary = "本人考勤详情", description = "查看后未读状态会变为已读.")
    @GetMapping("/detail")
    public ApiResponse<RecordDetail> detail(
            @Parameter(description = "考勤批次 ID")
            @RequestParam Long batchId,
            HttpServletRequest request) {
        return ApiResponse.ok(signService.myDetail(batchId, SessionUtil.current(request).getId()));
    }

    @Operation(summary = "签字确认考勤", description = "已确认的记录重复提交不会覆盖原签字.")
    @PostMapping("/confirm")
    public ApiResponse<RecordDetail> confirm(
            @Parameter(description = "考勤批次 ID")
            @RequestParam Long batchId,
            @RequestBody ConfirmRequest body,
            HttpServletRequest request) {
        return ApiResponse.ok(signService.confirm(batchId, SessionUtil.current(request).getId(),
                Req.trim(body.getSignatureImage()), body.isAgree()));
    }
}
