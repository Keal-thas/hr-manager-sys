package com.hrmanager.notice.service;

import com.hrmanager.common.BusinessException;
import org.springframework.util.StringUtils;

/** 通知和模板的标题, 内容用同一套限制, 模板内容可以直接发布. */
final class NoticeText {

    private static final int MAX_TITLE_LENGTH = 100;
    private static final int MAX_CONTENT_LENGTH = 10000;

    private NoticeText() {
    }

    /** @param subject 用在提示里: "通知" 或 "模板" */
    static void check(String subject, String title, String content) {
        if (!StringUtils.hasText(title)) {
            throw new BusinessException(subject + "标题不能为空");
        }
        if (!StringUtils.hasText(content)) {
            throw new BusinessException(subject + "内容不能为空");
        }
        checkLength(subject, title, content);
    }

    /** 只检查长度, 空值放过. */
    static void checkLength(String subject, String title, String content) {
        if (title != null && title.length() > MAX_TITLE_LENGTH) {
            throw new BusinessException(subject + "标题不能超过" + MAX_TITLE_LENGTH + "个字符");
        }
        if (content != null && content.length() > MAX_CONTENT_LENGTH) {
            throw new BusinessException(subject + "内容不能超过" + MAX_CONTENT_LENGTH + "个字符");
        }
    }
}
