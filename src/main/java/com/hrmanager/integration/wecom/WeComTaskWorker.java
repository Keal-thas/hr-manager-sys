package com.hrmanager.integration.wecom;

import com.hrmanager.common.RequestLogFilter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 每个应用实例都运行. 认领靠数据库行锁, 所以实例越多处理越快, 也不会重复发送.
 * 发送在事务之外进行, 只在认领和写结果时占用短事务.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WeComTaskWorker {

    private final WeComProperties properties;
    private final WeComTaskService taskService;
    private final WeComNotifier notifier;

    @Scheduled(fixedDelayString = "${hrms.wecom.task.poll-interval-ms:2000}")
    public void deliverDue() {
        if (!properties.isReady()) {
            return;
        }
        List<WeComTask> tasks = taskService.claim(properties.getTask().getBatchSize());
        if (!tasks.isEmpty()) {
            log.info("wecom tasks claimed: {}", tasks.size());
        }
        for (WeComTask task : tasks) {
            deliverOne(task);
        }
    }

    @Scheduled(cron = "${hrms.wecom.task.cleanup-cron:0 30 3 * * *}")
    public void cleanup() {
        taskService.cleanup();
    }

    private void deliverOne(WeComTask task) {
        String previous = MDC.get(RequestLogFilter.TRACE_ID);
        if (task.getTraceId() != null) {
            MDC.put(RequestLogFilter.TRACE_ID, task.getTraceId());
        }
        try {
            taskService.complete(task, notifier.deliver(task));
        } catch (Exception ex) {
            // 结果没写成功: 任务停在 SENDING, 租约到期后会被重新认领
            log.error("wecom task processing failed, id={}", task.getId(), ex);
        } finally {
            if (previous == null) {
                MDC.remove(RequestLogFilter.TRACE_ID);
            } else {
                MDC.put(RequestLogFilter.TRACE_ID, previous);
            }
        }
    }
}
