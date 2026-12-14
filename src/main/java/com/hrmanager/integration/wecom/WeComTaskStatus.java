package com.hrmanager.integration.wecom;

/** 推送任务状态, 见 ADR-018. 库里存枚举名, {@link WeComTaskMapper} 的 SQL 按名字匹配. */
public enum WeComTaskStatus {
    PENDING,
    SENDING,
    SENT,
    SKIPPED,
    DEAD
}
