package com.hrmanager.common;

/**
 * 把用户输入放进日志前先处理: 去掉换行等控制字符 (防止伪造日志行) 并限制长度.
 * 只用于来自请求的、不可信的字符串, 如登录时填写的工号.
 */
public final class LogText {

    private static final int MAX_LENGTH = 64;

    private LogText() {
    }

    public static String safe(String value) {
        if (value == null) {
            return "null";
        }
        StringBuilder sb = new StringBuilder(Math.min(value.length(), MAX_LENGTH));
        for (int i = 0; i < value.length() && sb.length() < MAX_LENGTH; i++) {
            char c = value.charAt(i);
            sb.append(Character.isISOControl(c) ? '?' : c);
        }
        if (value.length() > MAX_LENGTH) {
            sb.append("...");
        }
        return sb.toString();
    }
}
