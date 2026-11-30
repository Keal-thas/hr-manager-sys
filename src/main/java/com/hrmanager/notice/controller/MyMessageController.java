package com.hrmanager.notice.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.hrmanager.common.CountResult;
import com.hrmanager.common.ApiResponse;
import com.hrmanager.common.PageResult;
import com.hrmanager.common.SessionUtil;
import com.hrmanager.notice.entity.SysMessage;
import com.hrmanager.notice.service.MessageService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;

@Tag(name = "我的消息", description = "本人站内消息")
@RestController
@RequestMapping("/api/my/messages")
@RequiredArgsConstructor
public class MyMessageController {

    private final MessageService messageService;

    @Operation(summary = "消息列表")
    @GetMapping
    public ApiResponse<PageResult<SysMessage>> page(
            @Parameter(description = "页码, 从 1 开始")
            @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "每页条数")
            @RequestParam(defaultValue = "10") int size,
            @Parameter(description = "消息类型", schema = @Schema(allowableValues = {"NOTICE", "ATTENDANCE", "ATTENDANCE_REMIND", "ATTENDANCE_ABNORMAL"}))
            @RequestParam(required = false) String type,
            @Parameter(description = "阅读状态", schema = @Schema(allowableValues = {"READ", "UNREAD"}))
            @RequestParam(required = false) String status,
            @Parameter(description = "标题关键字")
            @RequestParam(required = false) String keyword,
            @Parameter(description = "仅未读, status 为 READ 时忽略")
            @RequestParam(required = false) Boolean unreadOnly,
            HttpServletRequest request) {
        return ApiResponse.ok(messageService.page(SessionUtil.current(request).getId(), page, size,
                type, status, keyword, unreadOnly));
    }

    @Operation(summary = "消息详情")
    @GetMapping("/{id}")
    public ApiResponse<SysMessage> detail(
            @Parameter(description = "ID")
            @PathVariable Long id,
            HttpServletRequest request) {
        return ApiResponse.ok(messageService.get(id, SessionUtil.current(request).getId()));
    }

    @Operation(summary = "未读消息数")
    @GetMapping("/unread-count")
    public ApiResponse<CountResult> unreadCount(HttpServletRequest request) {
        long count = messageService.unreadCount(SessionUtil.current(request).getId());
        return ApiResponse.ok(new CountResult(count));
    }

    @Operation(summary = "标记单条已读")
    @PostMapping("/{id}/read")
    public ApiResponse<Void> read(
            @Parameter(description = "ID")
            @PathVariable Long id,
            HttpServletRequest request) {
        messageService.read(id, SessionUtil.current(request).getId());
        return ApiResponse.ok();
    }

    @Operation(summary = "全部标记已读")
    @PostMapping("/read-all")
    public ApiResponse<Void> readAll(HttpServletRequest request) {
        messageService.readAll(SessionUtil.current(request).getId());
        return ApiResponse.ok();
    }
}
