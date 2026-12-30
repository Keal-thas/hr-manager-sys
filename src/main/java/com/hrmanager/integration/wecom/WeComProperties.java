package com.hrmanager.integration.wecom;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.Arrays;
import java.util.List;

@Data
@Component
@ConfigurationProperties(prefix = "hrms.wecom")
public class WeComProperties {

    private boolean enabled;
    /** 外网 H5 是否允许工号密码登录; 默认关闭, 仅测试或应急时临时开启. */
    private boolean externalPasswordLoginEnabled;
    private String corpId;
    private String agentId;
    private String secret;
    private String baseUrl = "https://qyapi.weixin.qq.com";
    private int connectTimeoutMs = 3000;
    private int readTimeoutMs = 5000;
    private boolean useEmployeeNoFallback = true;
    private int maxContentLength = 2000;
    private Task task = new Task();

    /** 推送任务队列的参数, 见 ADR-018. */
    @Data
    public static class Task {
        /** 定时任务的间隔, 由 @Scheduled 读取. */
        private int pollIntervalMs = 2000;
        /** 每次最多认领多少条, 同时限制了对企微的发送速度. */
        private int batchSize = 50;
        /** 最多尝试几次, 用尽后进入 DEAD. */
        private int maxAttempts = 4;
        /** 第 1, 2, 3 次失败后分别等多久再试 (秒), 之后沿用最后一个. */
        private List<Integer> retryDelaysSeconds = Arrays.asList(10, 60, 300);
        /** 认领后的租约; 超过仍未完成视为实例已崩溃, 任务回到待发. 要大于一批的最长处理时间. */
        private int leaseSeconds = 300;
        private int finishedRetentionDays = 7;
        private int deadRetentionDays = 90;
    }

    /** 超过长度上限的内容截断, 发送和日志用同一规则. */
    public String truncateContent(String content) {
        if (content == null) {
            return "";
        }
        return maxContentLength > 0 && content.length() > maxContentLength
                ? content.substring(0, maxContentLength) : content;
    }

    public boolean isConfigured() {
        return StringUtils.hasText(corpId) && StringUtils.hasText(agentId) && StringUtils.hasText(secret);
    }

    public boolean isReady() {
        return enabled && isConfigured();
    }
}
