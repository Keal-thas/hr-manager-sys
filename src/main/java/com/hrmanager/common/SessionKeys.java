package com.hrmanager.common;

public final class SessionKeys {

    /** 会话里只存用户 ID 和会话版本, 身份和权限每个请求从库里取, 所以变更立即生效. */
    public static final String USER_ID = "USER_ID";
    public static final String SESSION_VERSION = "SESSION_VERSION";
    /** 请求属性: 本次请求的登录用户 ({@link LoginUser}), 不存进会话. */
    public static final String LOGIN_USER = "LOGIN_USER";
    /** 登录时刻 (毫秒时间戳), 用于判断绝对过期. */
    public static final String LOGIN_AT = "LOGIN_AT";

    private SessionKeys() {
    }
}
