package com.hrmanager.integration.wecom;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "企业微信接入状态")
public class WeComStatus {

    @Schema(description = "是否启用")
    private boolean enabled;

    @Schema(description = "配置是否齐全")
    private boolean configured;

    @Schema(description = "是否可发送")
    private boolean ready;

    @Schema(description = "应用 AgentId")
    private String agentId;

    @Schema(description = "未映射 UserID 时是否用工号代替")
    private boolean useEmployeeNoFallback;

    @Schema(description = "待发送的任务数 (含等待重试)")
    private long pendingTasks;

    @Schema(description = "重试用尽的任务数, 需要人工处理")
    private long deadTasks;
}
