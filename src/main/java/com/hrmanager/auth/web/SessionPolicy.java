package com.hrmanager.auth.web;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * 会话策略. 无操作过期由 server.servlet.session.timeout 控制 (默认 30 分钟);
 * 这里是绝对上限: 从登录算起超过该时长必须重新登录, 防止被盗的会话一直有效.
 */
@Data
@ConfigurationProperties(prefix = "hrms.session")
public class SessionPolicy {

    private Duration absoluteTimeout = Duration.ofHours(8);
}
