package com.hrmanager.attendance.service;

import com.hrmanager.common.BusinessException;

/** 手动考勤提醒的类型: 提醒未确认的人, 或提醒有异常且未读的人. */
public enum RemindType {
    ATTENDANCE,
    ABNORMAL;

    /** 大小写不敏感. */
    public static RemindType parse(String value) {
        for (RemindType item : values()) {
            if (item.name().equalsIgnoreCase(value)) {
                return item;
            }
        }
        throw new BusinessException("提醒类型不合法");
    }
}
