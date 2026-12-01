package com.hrmanager.notice.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.hrmanager.notice.dto.PublishNoticeRequest;
import com.hrmanager.notice.dto.PublishNoticeResult;
import com.hrmanager.notice.dto.Recipient;
import com.hrmanager.notice.service.RecipientService;
import com.hrmanager.integration.transfer.service.TransferBizType;
import com.hrmanager.integration.transfer.service.TransferLogService;
import io.swagger.v3.oas.annotations.media.Content;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;
import com.hrmanager.common.ApiResponse;
import com.hrmanager.common.PageResult;
import com.hrmanager.common.SessionUtil;
import com.hrmanager.notice.entity.MessageNotice;
import com.hrmanager.notice.entity.NoticeTemplate;
import com.hrmanager.notice.service.NoticeService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.util.List;

@Tag(name = "通知管理", description = "通知发布需要 admin-notice 权限, 模板需要 admin-template 权限")
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class NoticeAdminController {

    private final NoticeService noticeService;
    private final RecipientService recipientService;
    private final TransferLogService transferLogService;

    @Operation(summary = "通知列表")
    @GetMapping("/notices")
    public ApiResponse<PageResult<MessageNotice>> notices(
            @Parameter(description = "页码, 从 1 开始")
            @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "每页条数")
            @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.ok(noticeService.page(page, size));
    }

    @Operation(summary = "通知详情")
    @GetMapping("/notices/detail")
    public ApiResponse<MessageNotice> notice(
            @Parameter(description = "ID")
            @RequestParam Long id) {
        return ApiResponse.ok(noticeService.get(id));
    }

    @Operation(summary = "发布通知", description = "按发送对象给在用员工生成站内消息.")
    @PostMapping("/notices")
    public ApiResponse<PublishNoticeResult> publish(@RequestBody PublishNoticeRequest body, HttpServletRequest request) {
        return ApiResponse.ok(noticeService.publish(body, SessionUtil.current(request).getId()));
    }

    @Operation(summary = "搜索通知接收人", description = "在用员工, 按工号或姓名, 最多返回 20 条.")
    @GetMapping("/notices/recipients")
    public ApiResponse<List<Recipient>> recipients(
            @Parameter(description = "工号或姓名")
            @RequestParam(required = false) String keyword) {
        return ApiResponse.ok(recipientService.search(keyword));
    }

    @Operation(summary = "下载指定人员导入模板")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "xlsx 文件",
            content = @Content(mediaType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                    schema = @Schema(type = "string", format = "binary")))
    @GetMapping("/notices/recipients/template")
    public ResponseEntity<byte[]> recipientTemplate() {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"notice-recipients-template.xlsx\"")
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(recipientService.template());
    }

    @Operation(summary = "导入指定人员名单",
            description = "只解析名单并返回匹配到的在用员工, 不发送通知. 任一工号匹配不到则整批失败.")
    @PostMapping("/notices/recipients/import")
    public ApiResponse<List<Recipient>> importRecipients(
            @Parameter(description = "上传文件")
            @RequestParam("file") MultipartFile file,
            HttpServletRequest request) {
        return ApiResponse.ok(transferLogService.recordImport(SessionUtil.current(request),
                TransferBizType.NOTICE_RECIPIENT, null, "通知指定人员名单", file,
                () -> recipientService.parse(file),
                (recipients, entry) -> entry.setRowCount(recipients.size())));
    }

    @Operation(summary = "通知模板列表")
    @GetMapping("/templates")
    public ApiResponse<List<NoticeTemplate>> templates(
            @Parameter(description = "模板状态, 默认 ACTIVE", schema = @Schema(allowableValues = {"ACTIVE", "DISABLED", "ALL"}))
            @RequestParam(required = false) String status,
            @Parameter(description = "标题关键字")
            @RequestParam(required = false) String keyword) {
        return ApiResponse.ok(noticeService.templates(status, keyword));
    }

    @Operation(summary = "新增通知模板")
    @PostMapping("/templates")
    public ApiResponse<NoticeTemplate> createTemplate(@RequestBody NoticeTemplate body) {
        return ApiResponse.ok(noticeService.createTemplate(body));
    }

    @Operation(summary = "修改通知模板", description = "仅修改标题和内容, 空值保持原值.")
    @PostMapping("/templates/update")
    public ApiResponse<NoticeTemplate> updateTemplate(
            @Parameter(description = "ID")
            @RequestParam Long id,
            @RequestBody NoticeTemplate body) {
        return ApiResponse.ok(noticeService.updateTemplate(id, body));
    }

    @Operation(summary = "停用通知模板")
    @PostMapping("/templates/disable")
    public ApiResponse<Void> disableTemplate(
            @Parameter(description = "ID")
            @RequestParam Long id) {
        noticeService.disableTemplate(id);
        return ApiResponse.ok();
    }

    @Operation(summary = "启用通知模板")
    @PostMapping("/templates/restore")
    public ApiResponse<Void> restoreTemplate(
            @Parameter(description = "ID")
            @RequestParam Long id) {
        noticeService.restoreTemplate(id);
        return ApiResponse.ok();
    }
}
