package com.hrmanager.common;

public final class Req {

    private Req() {
    }

    public static String trim(String value) {
        return value == null ? null : value.trim();
    }
}
