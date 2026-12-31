package com.hrmanager.config.seed;

import com.hrmanager.notice.entity.MessageType;
import com.hrmanager.notice.entity.SysMessage;
import com.hrmanager.notice.mapper.SysMessageMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/** 演示数据直接写站内消息, 不走 WeCom 推送. */
@Component
@RequiredArgsConstructor
public class DemoMessageWriter {

    private final SysMessageMapper messageMapper;

    void write(Long userId, MessageType type, String title, String content, Long bizId, boolean read,
               LocalDateTime createdAt) {
        SysMessage message = new SysMessage();
        message.setUserId(userId);
        message.setType(type);
        message.setTitle(title);
        message.setContent(content);
        message.setBizId(bizId);
        message.setReadFlag(read);
        message.setCreatedAt(createdAt);
        messageMapper.insert(message);
    }
}
