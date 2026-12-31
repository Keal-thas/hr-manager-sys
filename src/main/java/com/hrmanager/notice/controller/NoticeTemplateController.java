package com.hrmanager.notice.controller;

import com.hrmanager.common.Menus;
import com.hrmanager.common.RequiresPermission;
import com.hrmanager.common.ApiResponse;
import com.hrmanager.common.EnableStatus;
import com.hrmanager.notice.dto.TemplateSaveRequest;
import com.hrmanager.notice.entity.NoticeTemplate;
import com.hrmanager.notice.service.NoticeTemplateService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "通知模板", description = "需要 admin-template 权限")
@RequiresPermission(Menus.ADMIN_TEMPLATE)
@RestController
@RequestMapping("/api/internal/admin")
@RequiredArgsConstructor
public class NoticeTemplateController {

    private final NoticeTemplateService templateService;

    @Operation(summary = "通知模板列表")
    @GetMapping("/templates")
    public ApiResponse<List<NoticeTemplate>> templates(
            @Parameter(description = "模板状态, 默认 ACTIVE", schema = @Schema(allowableValues = {"ACTIVE", "DISABLED", "ALL"}))
            @RequestParam(required = false) String status,
            @Parameter(description = "标题关键字")
            @RequestParam(required = false) String keyword) {
        return ApiResponse.ok(templateService.list(status, keyword));
    }

    @Operation(summary = "新增通知模板")
    @PostMapping("/templates")
    public ApiResponse<NoticeTemplate> createTemplate(@RequestBody TemplateSaveRequest body) {
        return ApiResponse.ok(templateService.create(body));
    }

    @Operation(summary = "修改通知模板", description = "仅修改标题和内容, 空值保持原值.")
    @PostMapping("/templates/update")
    public ApiResponse<NoticeTemplate> updateTemplate(
            @Parameter(description = "ID")
            @RequestParam Long id,
            @RequestBody TemplateSaveRequest body) {
        return ApiResponse.ok(templateService.update(id, body));
    }

    @Operation(summary = "停用通知模板")
    @PostMapping("/templates/disable")
    public ApiResponse<Void> disableTemplate(
            @Parameter(description = "ID")
            @RequestParam Long id) {
        templateService.setStatus(id, EnableStatus.DISABLED);
        return ApiResponse.ok();
    }

    @Operation(summary = "启用通知模板")
    @PostMapping("/templates/restore")
    public ApiResponse<Void> restoreTemplate(
            @Parameter(description = "ID")
            @RequestParam Long id) {
        templateService.setStatus(id, EnableStatus.ACTIVE);
        return ApiResponse.ok();
    }
}
