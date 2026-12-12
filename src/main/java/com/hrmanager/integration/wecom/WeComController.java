package com.hrmanager.integration.wecom;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hrmanager.common.ApiResponse;
import com.hrmanager.common.PageResult;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;


@Tag(name = "企业微信", description = "需要 admin-notice 权限")
@RestController
@RequestMapping("/api/admin/wecom")
@RequiredArgsConstructor
public class WeComController {

    private final WeComProperties properties;
    private final WeComMessageLogMapper logMapper;
    private final WeComTaskService taskService;

    @Operation(summary = "接入状态")
    @GetMapping("/status")
    public ApiResponse<WeComStatus> status() {
        WeComStatus data = new WeComStatus();
        data.setEnabled(properties.isEnabled());
        data.setConfigured(properties.isConfigured());
        data.setReady(properties.isReady());
        data.setAgentId(properties.getAgentId());
        data.setUseEmployeeNoFallback(properties.isUseEmployeeNoFallback());
        data.setPendingTasks(taskService.count(WeComTask.PENDING));
        data.setDeadTasks(taskService.count(WeComTask.DEAD));
        return ApiResponse.ok(data);
    }

    @Operation(summary = "重发死信任务", description = "把重试用尽的任务放回队列, 返回条数. 先确认失败原因 (如企微配置, 网络) 已经排除.")
    @PostMapping("/tasks/retry-dead")
    public ApiResponse<Integer> retryDead() {
        return ApiResponse.ok(taskService.reviveDead());
    }

    @Operation(summary = "发送日志")
    @GetMapping("/logs")
    public ApiResponse<PageResult<WeComMessageLog>> logs(
            @Parameter(description = "页码, 从 1 开始")
            @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "每页条数")
            @RequestParam(defaultValue = "10") int size) {
        Page<WeComMessageLog> result = logMapper.selectPage(new Page<>(page, size),
                Wrappers.<WeComMessageLog>lambdaQuery().orderByDesc(WeComMessageLog::getCreatedAt)
                        .orderByDesc(WeComMessageLog::getId));
        return ApiResponse.ok(new PageResult<>(result.getRecords(), result.getTotal(),
                result.getCurrent(), result.getSize()));
    }
}
