package com.hrmanager.integration.wecom;

import com.hrmanager.user.entity.SysUser;
import com.hrmanager.user.mapper.SysUserMapper;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class WeComNotifierTest {

    private final WeComClient client = Mockito.mock(WeComClient.class);
    private final SysUserMapper userMapper = Mockito.mock(SysUserMapper.class);

    @Test
    void sentMessageIsReportedAsSent() {
        WeComNotifier notifier = new WeComNotifier(properties(false), client, userMapper);
        when(userMapper.selectById(10004L)).thenReturn(user(10004L, "10004", "wecom-10004"));

        WeComNotifier.Delivery delivery = notifier.deliver(task(10004L));

        verify(client).sendText(Mockito.eq("wecom-10004"), Mockito.contains("标题"));
        assertEquals(WeComMessageLog.STATUS_SENT, delivery.getEntry().getStatus());
        assertFalse(delivery.isRetryable());
    }

    @Test
    void userWithoutMappingIsSkipped() {
        WeComNotifier notifier = new WeComNotifier(properties(false), client, userMapper);
        when(userMapper.selectById(Mockito.anyLong())).thenReturn(user(10004L, "10004", null));

        WeComNotifier.Delivery delivery = notifier.deliver(task(10004L));

        assertEquals(WeComMessageLog.STATUS_SKIPPED, delivery.getEntry().getStatus());
        Mockito.verifyNoInteractions(client);
    }

    @Test
    void missingUserIsSkipped() {
        WeComNotifier notifier = new WeComNotifier(properties(false), client, userMapper);
        when(userMapper.selectById(Mockito.anyLong())).thenReturn(null);

        WeComNotifier.Delivery delivery = notifier.deliver(task(99L));

        assertEquals(WeComMessageLog.STATUS_SKIPPED, delivery.getEntry().getStatus());
    }

    @Test
    void temporaryFailureIsRetryable() {
        WeComNotifier notifier = new WeComNotifier(properties(false), client, userMapper);
        when(userMapper.selectById(Mockito.anyLong())).thenReturn(user(10004L, "10004", "wecom-10004"));
        Mockito.doThrow(new WeComException(45009, "api freq out of limit")).when(client)
                .sendText(Mockito.anyString(), Mockito.anyString());

        WeComNotifier.Delivery delivery = notifier.deliver(task(10004L));

        assertEquals(WeComMessageLog.STATUS_FAILED, delivery.getEntry().getStatus());
        assertEquals(45009, delivery.getEntry().getErrcode());
        assertTrue(delivery.isRetryable());
    }

    @Test
    void unknownWeComUserIsNotRetried() {
        WeComNotifier notifier = new WeComNotifier(properties(false), client, userMapper);
        when(userMapper.selectById(Mockito.anyLong())).thenReturn(user(10004L, "10004", "wecom-10004"));
        Mockito.doThrow(new WeComException(60111, "userid not found")).when(client)
                .sendText(Mockito.anyString(), Mockito.anyString());

        WeComNotifier.Delivery delivery = notifier.deliver(task(10004L));

        assertEquals(WeComMessageLog.STATUS_FAILED, delivery.getEntry().getStatus());
        assertFalse(delivery.isRetryable());
    }

    @Test
    void networkErrorIsRetryable() {
        WeComNotifier notifier = new WeComNotifier(properties(false), client, userMapper);
        when(userMapper.selectById(Mockito.anyLong())).thenReturn(user(10004L, "10004", "wecom-10004"));
        Mockito.doThrow(new IllegalStateException("connection reset")).when(client)
                .sendText(Mockito.anyString(), Mockito.anyString());

        WeComNotifier.Delivery delivery = notifier.deliver(task(10004L));

        assertEquals(-1, delivery.getEntry().getErrcode());
        assertTrue(delivery.isRetryable());
    }

    private WeComTask task(Long userId) {
        WeComTask task = new WeComTask();
        task.setUserId(userId);
        task.setScene("NOTICE");
        task.setTitle("标题");
        task.setContent("内容");
        return task;
    }

    private WeComProperties properties(boolean fallback) {
        WeComProperties properties = new WeComProperties();
        properties.setEnabled(true);
        properties.setCorpId("corp");
        properties.setAgentId("1000002");
        properties.setSecret("secret");
        properties.setUseEmployeeNoFallback(fallback);
        return properties;
    }

    private SysUser user(Long id, String employeeNo, String wecomUserId) {
        SysUser user = new SysUser();
        user.setId(id);
        user.setEmployeeNo(employeeNo);
        user.setName("李四");
        user.setWecomUserId(wecomUserId);
        return user;
    }
}
