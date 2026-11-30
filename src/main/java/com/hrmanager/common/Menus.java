package com.hrmanager.common;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

public final class Menus {

    private Menus() {
    }

    private static MenuItem menu(String code, String name) {
        return new MenuItem(code, name);
    }

    public static final List<MenuItem> ALL = Arrays.asList(
            menu("dashboard", "首页"),
            menu("my-attendance", "我的考勤"),
            menu("my-messages", "消息通知"),
            menu("profile", "个人中心"),
            menu("admin-attendance", "考勤管理"),
            menu("admin-notice", "通知发布"),
            menu("admin-template", "通知模板"),
            menu("admin-dept", "部门管理"),
            menu("admin-role", "角色管理"),
            menu("admin-user", "用户管理")
    );

    public static List<MenuItem> forPermissions(Set<String> permissions) {
        if (permissions == null || permissions.isEmpty()) {
            return new ArrayList<>();
        }
        if (permissions.contains("*")) {
            return ALL;
        }
        List<MenuItem> result = new ArrayList<>();
        for (MenuItem item : ALL) {
            if (permissions.contains(item.getCode())) {
                result.add(item);
            }
        }
        return result;
    }
}
