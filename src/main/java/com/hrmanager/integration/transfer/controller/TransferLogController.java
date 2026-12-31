package com.hrmanager.integration.transfer.controller;

import com.hrmanager.common.Menus;
import com.hrmanager.common.RequiresPermission;
import com.hrmanager.integration.transfer.service.TransferBizType;
import com.hrmanager.integration.transfer.entity.TransferAction;
import com.hrmanager.common.Downloads;
import com.hrmanager.common.ApiResponse;
import com.hrmanager.common.PageResult;
import com.hrmanager.common.SessionUtil;
import com.hrmanager.integration.transfer.dto.StoredFile;
import com.hrmanager.integration.transfer.entity.FileTransferLog;
import com.hrmanager.integration.transfer.service.TransferLogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;

@Tag(name = "导入导出记录", description = "需要权限 admin-transfer")
@RequiresPermission(Menus.ADMIN_TRANSFER)
@RestController
@RequestMapping("/api/internal/admin/transfers")
@RequiredArgsConstructor
public class TransferLogController {

    private final TransferLogService transferLogService;

    @Operation(summary = "导入导出记录列表")
    @GetMapping
    public ApiResponse<PageResult<FileTransferLog>> page(
            @Parameter(description = "页码, 从 1 开始")
            @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "每页条数")
            @RequestParam(defaultValue = "10") int size,
            @Parameter(description = "动作")
            @RequestParam(required = false) TransferAction action,
            @Parameter(description = "业务类型")
            @RequestParam(required = false) TransferBizType bizType,
            @Parameter(description = "是否成功")
            @RequestParam(required = false) Boolean success,
            @Parameter(description = "操作人工号, 姓名或文件名")
            @RequestParam(required = false) String keyword) {
        return ApiResponse.ok(transferLogService.page(page, size, action, bizType, success, keyword));
    }

    @Operation(summary = "下载导入的原文件", description = "下载行为也会记录.")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "原文件",
            content = @Content(mediaType = "application/octet-stream",
                    schema = @Schema(type = "string", format = "binary")))
    @GetMapping("/file")
    public ResponseEntity<byte[]> file(
            @Parameter(description = "记录 ID")
            @RequestParam Long id,
            HttpServletRequest request) {
        StoredFile file = transferLogService.download(SessionUtil.current(request), id);
        return Downloads.attachment(file.getContent(), file.getFileName() == null ? "file" : file.getFileName(),
                MediaType.APPLICATION_OCTET_STREAM);
    }
}
