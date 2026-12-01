package com.hrmanager.common;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

public final class Menus {

    private Menus() {
    }

    private static MenuItem menu(String code, String name) {
        return new MenuItem(code, name, null);
    }

    private static MenuItem group(String code, String name, MenuItem... children) {
        return new MenuItem(code, name, Arrays.asList(children));
    }

    public static final List<MenuItem> ALL = Arrays.asList(
            menu("dashboard", "首页"),
            group("group-my", "我的",
                    menu("my-attendance", "我的考勤"),
                    menu("my-messages", "消息通知"),
                    menu("profile", "个人中心")),
            menu("admin-attendance", "考勤管理"),
            group("group-notice", "通知管理",
                    menu("admin-notice", "通知发布"),
                    menu("admin-template", "通知模板")),
            group("group-system", "系统管理",
                    menu("admin-dept", "部门管理"),
                    menu("admin-role", "角色管理"),
                    menu("admin-user", "用户管理"),
                    menu("admin-transfer", "导入导出记录"))
    );

    public static List<MenuItem> forPermissions(Set<String> permissions) {
        if (permissions == null || permissions.isEmpty()) {
            return new ArrayList<>();
        }
        if (permissions.contains("*")) {
            return ALL;
        }
        return filter(ALL, permissions);
    }

    /** 按权限过滤菜单树, 没有可见子菜单的分组一并去掉. */
    private static List<MenuItem> filter(List<MenuItem> items, Set<String> permissions) {
        List<MenuItem> result = new ArrayList<>();
        for (MenuItem item : items) {
            if (item.getChildren() == null) {
                if (permissions.contains(item.getCode())) {
                    result.add(item);
                }
                continue;
            }
            List<MenuItem> children = filter(item.getChildren(), permissions);
            if (!children.isEmpty()) {
                result.add(new MenuItem(item.getCode(), item.getName(), children));
            }
        }
        return result;
    }
}
