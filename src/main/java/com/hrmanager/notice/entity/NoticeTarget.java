package com.hrmanager.notice.entity;

import com.hrmanager.common.BusinessException;

/** 通知的发送对象. 库里存枚举名. */
public enum NoticeTarget {
    ALL,
    DEPT,
    USER;

    /** 大小写不敏感. */
    public static NoticeTarget parse(String value) {
        for (NoticeTarget item : values()) {
            if (item.name().equalsIgnoreCase(value)) {
                return item;
            }
        }
        throw new BusinessException("通知目标类型不合法");
    }
}
