package com.hrmanager.attendance.entity;

/** 员工考勤的确认状态, 只能向后流转: 未读 -> 已读 -> 已确认. 库里存枚举名. */
public enum AttendanceStatus {
    UNREAD,
    READ,
    CONFIRMED
}
