package com.hrmanager.integration.wecom;

import com.hrmanager.user.entity.SysUser;
import com.hrmanager.user.mapper.SysUserMapper;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/** 发送一条任务并给出结果, 不负责重试和落库; 重试和状态由 {@link WeComTaskService} 处理. */
@Slf4j
@Component
@RequiredArgsConstructor
public class WeComNotifier {

    /** 重试也没有用的企微错误: 60111 UserID 不存在, 81013 UserID, 部门, 标签全部非法. */
    private static final Set<Integer> PERMANENT_ERRCODES = new HashSet<>(Arrays.asList(60111, 81013));

    private final WeComProperties properties;
    private final WeComClient client;
    private final SysUserMapper userMapper;

    public boolean isEnabled() {
        return properties.isReady();
    }

    /** 同步发送. 网络调用在这里, 不要放进数据库事务里. */
    public Delivery deliver(WeComTask task) {
        WeComMessageLog entry = new WeComMessageLog();
        entry.setUserId(task.getUserId());
        entry.setScene(task.getScene());
        entry.setTitle(task.getTitle());
        entry.setContent(truncate(task.getContent()));

        SysUser user = userMapper.selectById(task.getUserId());
        if (user == null) {
            entry.setStatus(WeComMessageLog.STATUS_SKIPPED);
            entry.setErrmsg("用户不存在");
            return new Delivery(entry, false);
        }
        String wecomUserId = resolveUserId(user);
        entry.setEmployeeNo(user.getEmployeeNo());
        entry.setWecomUserId(wecomUserId);
        if (!StringUtils.hasText(wecomUserId)) {
            entry.setStatus(WeComMessageLog.STATUS_SKIPPED);
            entry.setErrmsg("未配置企业微信 UserID");
            return new Delivery(entry, false);
        }

        try {
            client.sendText(wecomUserId, format(task.getTitle(), task.getContent()));
            entry.setStatus(WeComMessageLog.STATUS_SENT);
            return new Delivery(entry, false);
        } catch (WeComException ex) {
            entry.setStatus(WeComMessageLog.STATUS_FAILED);
            entry.setErrcode(ex.getErrcode());
            entry.setErrmsg(ex.getMessage());
            log.warn("wecom send failed, user={}, errcode={}, errmsg={}",
                    user.getEmployeeNo(), ex.getErrcode(), ex.getMessage());
            return new Delivery(entry, !PERMANENT_ERRCODES.contains(ex.getErrcode()));
        } catch (Exception ex) {
            entry.setStatus(WeComMessageLog.STATUS_FAILED);
            entry.setErrcode(-1);
            entry.setErrmsg(ex.getMessage());
            log.warn("wecom send failed, user={}", user.getEmployeeNo(), ex);
            return new Delivery(entry, true);
        }
    }

    private String resolveUserId(SysUser user) {
        if (StringUtils.hasText(user.getWecomUserId())) {
            return user.getWecomUserId();
        }
        return properties.isUseEmployeeNoFallback() ? user.getEmployeeNo() : null;
    }

    private String format(String title, String content) {
        String safeTitle = StringUtils.hasText(title) ? title : "系统通知";
        String safeContent = content == null ? "" : content;
        return safeTitle + "\n" + safeContent;
    }

    private String truncate(String content) {
        if (content == null) {
            return "";
        }
        int max = properties.getMaxContentLength();
        if (max > 0 && content.length() > max) {
            return content.substring(0, max);
        }
        return content;
    }

    /** 一次发送的结果. entry 是准备写入发送日志的记录; 失败且 retryable 为 true 时由调用方决定是否重试. */
    @Getter
    public static class Delivery {
        private final WeComMessageLog entry;
        private final boolean retryable;

        public Delivery(WeComMessageLog entry, boolean retryable) {
            this.entry = entry;
            this.retryable = retryable;
        }
    }
}
