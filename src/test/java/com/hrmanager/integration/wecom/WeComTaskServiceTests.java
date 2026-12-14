package com.hrmanager.integration.wecom;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.hrmanager.support.AbstractApiTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 任务队列的状态流转, 使用真实数据库 (FOR UPDATE SKIP LOCKED 需要 MySQL 8). */
@Transactional
class WeComTaskServiceTests extends AbstractApiTest {

    @Autowired
    private WeComTaskService service;
    @Autowired
    private WeComTaskMapper taskMapper;
    @Autowired
    private WeComMessageLogMapper logMapper;

    @Test
    void claimTakesOnlyDueTasksAndOnlyOnce() {
        WeComTask due = insert(LocalDateTime.now().minusSeconds(5));
        WeComTask later = insert(LocalDateTime.now().plusHours(1));

        List<WeComTask> first = service.claim(10);
        assertEquals(1, first.size());
        assertEquals(due.getId(), first.get(0).getId());
        assertEquals(WeComTaskStatus.SENDING, taskMapper.selectById(due.getId()).getStatus());
        assertEquals(WeComTaskStatus.PENDING, taskMapper.selectById(later.getId()).getStatus());

        assertTrue(service.claim(10).isEmpty());
    }

    @Test
    void successfulDeliveryFinishesTheTaskAndWritesTheLog() {
        WeComTask task = claimOne();
        long before = logMapper.selectCount(Wrappers.<WeComMessageLog>lambdaQuery());

        service.complete(task, delivery(WeComSendStatus.SENT, null, false));

        WeComTask stored = taskMapper.selectById(task.getId());
        assertEquals(WeComTaskStatus.SENT, stored.getStatus());
        assertEquals(1, stored.getAttempts().intValue());
        assertEquals(before + 1, logMapper.selectCount(Wrappers.<WeComMessageLog>lambdaQuery()));
    }

    @Test
    void temporaryFailureSchedulesARetryWithoutALog() {
        WeComTask task = claimOne();
        long before = logMapper.selectCount(Wrappers.<WeComMessageLog>lambdaQuery());

        service.complete(task, delivery(WeComSendStatus.FAILED, 45009, true));

        WeComTask stored = taskMapper.selectById(task.getId());
        assertEquals(WeComTaskStatus.PENDING, stored.getStatus());
        assertEquals(1, stored.getAttempts().intValue());
        assertTrue(stored.getNextAttemptAt().isAfter(LocalDateTime.now().plusSeconds(5)));
        assertEquals(before, logMapper.selectCount(Wrappers.<WeComMessageLog>lambdaQuery()));
    }

    @Test
    void taskBecomesDeadAfterTheLastAttemptAndCanBeRevived() {
        WeComTask task = insert(LocalDateTime.now().minusSeconds(5));
        task.setAttempts(3);
        taskMapper.updateById(task);
        WeComTask claimed = service.claim(10).get(0);

        service.complete(claimed, delivery(WeComSendStatus.FAILED, 45009, true));

        assertEquals(WeComTaskStatus.DEAD, taskMapper.selectById(task.getId()).getStatus());
        assertEquals(1, service.count(WeComTaskStatus.DEAD));

        assertEquals(1, service.reviveDead());
        WeComTask revived = taskMapper.selectById(task.getId());
        assertEquals(WeComTaskStatus.PENDING, revived.getStatus());
        assertEquals(0, revived.getAttempts().intValue());
    }

    @Test
    void expiredLeaseReturnsTheTaskToTheQueue() {
        WeComTask task = claimOne();
        task.setLockedUntil(LocalDateTime.now().minusMinutes(1));
        taskMapper.updateById(task);

        List<WeComTask> reclaimed = service.claim(10);

        assertEquals(1, reclaimed.size());
        assertEquals(task.getId(), reclaimed.get(0).getId());
    }

    private WeComTask claimOne() {
        insert(LocalDateTime.now().minusSeconds(5));
        List<WeComTask> claimed = service.claim(10);
        assertEquals(1, claimed.size());
        return claimed.get(0);
    }

    private WeComTask insert(LocalDateTime nextAttemptAt) {
        WeComTask task = new WeComTask();
        task.setUserId(10004L);
        task.setScene("NOTICE");
        task.setTitle("标题");
        task.setContent("内容");
        task.setStatus(WeComTaskStatus.PENDING);
        task.setAttempts(0);
        task.setNextAttemptAt(nextAttemptAt);
        taskMapper.insert(task);
        return task;
    }

    private WeComNotifier.Delivery delivery(WeComSendStatus status, Integer errcode, boolean retryable) {
        WeComMessageLog entry = new WeComMessageLog();
        entry.setUserId(10004L);
        entry.setStatus(status);
        entry.setErrcode(errcode);
        entry.setErrmsg(errcode == null ? null : "test error");
        return new WeComNotifier.Delivery(entry, retryable);
    }
}
