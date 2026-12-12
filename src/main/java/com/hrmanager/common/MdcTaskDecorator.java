package com.hrmanager.common;

import org.slf4j.MDC;
import org.springframework.core.task.TaskDecorator;

import java.util.Map;

/**
 * 把提交任务时的 MDC (含 trace_id) 带到线程池线程, 任务结束后恢复该线程原来的 MDC.
 * 恢复而不是清空: 线程池满时 CallerRunsPolicy 会让调用线程自己执行任务, 清空会把请求线程的 MDC 一起清掉.
 * 新建线程池时都要调用 setTaskDecorator(new MdcTaskDecorator()).
 */
public class MdcTaskDecorator implements TaskDecorator {

    @Override
    public Runnable decorate(Runnable task) {
        final Map<String, String> submitted = MDC.getCopyOfContextMap();
        return new Runnable() {
            @Override
            public void run() {
                Map<String, String> previous = MDC.getCopyOfContextMap();
                if (submitted == null) {
                    MDC.clear();
                } else {
                    MDC.setContextMap(submitted);
                }
                try {
                    task.run();
                } finally {
                    if (previous == null) {
                        MDC.clear();
                    } else {
                        MDC.setContextMap(previous);
                    }
                }
            }
        };
    }
}
