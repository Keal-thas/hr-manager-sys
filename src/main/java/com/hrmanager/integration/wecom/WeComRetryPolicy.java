package com.hrmanager.integration.wecom;

import java.util.List;

/** 重试策略: 第几次失败后等多久, 以及什么时候放弃. 纯逻辑, 便于单元测试. */
public class WeComRetryPolicy {

    private final List<Integer> delaysSeconds;
    private final int maxAttempts;

    public WeComRetryPolicy(List<Integer> delaysSeconds, int maxAttempts) {
        this.delaysSeconds = delaysSeconds;
        this.maxAttempts = maxAttempts;
    }

    /** attemptsMade: 已经尝试的次数 (含刚失败的这一次), 从 1 开始. 超出配置的间隔时沿用最后一个. */
    public int delaySeconds(int attemptsMade) {
        if (delaysSeconds == null || delaysSeconds.isEmpty()) {
            return 60;
        }
        int index = Math.min(Math.max(attemptsMade, 1), delaysSeconds.size()) - 1;
        return delaysSeconds.get(index);
    }

    /** 不可重试的错误, 或次数用尽, 就不再重试. */
    public boolean isFinal(int attemptsMade, boolean retryable) {
        return !retryable || attemptsMade >= maxAttempts;
    }
}
