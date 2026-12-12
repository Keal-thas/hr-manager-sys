package com.hrmanager.common;

public final class SessionKeys {

    public static final String LOGIN_USER = "LOGIN_USER";
    /** 登录时刻 (毫秒时间戳), 用于判断绝对过期. */
    public static final String LOGIN_AT = "LOGIN_AT";

    private SessionKeys() {
    }
}
