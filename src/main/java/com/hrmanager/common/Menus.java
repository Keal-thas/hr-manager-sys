package com.hrmanager.common;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class Menus {

    public static final String DASHBOARD = "dashboard";
    public static final String MY_ATTENDANCE = "my-attendance";
    public static final String MY_MESSAGES = "my-messages";
    public static final String PROFILE = "profile";
    public static final String ADMIN_ATTENDANCE = "admin-attendance";
    public static final String ADMIN_NOTICE = "admin-notice";
    public static final String ADMIN_TEMPLATE = "admin-template";
    public static final String ADMIN_DEPT = "admin-dept";
    public static final String ADMIN_ROLE = "admin-role";
    public static final String ADMIN_USER = "admin-user";
    public static final String ADMIN_TRANSFER = "admin-transfer";

    /** 叶子菜单编码, 顺序就是角色权限里的默认保存顺序. */
    private static final List<String> LEAF_CODES = Collections.unmodifiableList(Arrays.asList(
            DASHBOARD, MY_ATTENDANCE, MY_MESSAGES, PROFILE,
            ADMIN_ATTENDANCE, ADMIN_NOTICE, ADMIN_TEMPLATE,
            ADMIN_DEPT, ADMIN_ROLE, ADMIN_USER, ADMIN_TRANSFER));

    private static final Set<String> LEAF_CODE_SET = Collections.unmodifiableSet(new LinkedHashSet<>(LEAF_CODES));

    private Menus() {
    }

    private static MenuItem menu(String code, String name) {
        return new MenuItem(code, name, null);
    }

    private static MenuItem group(String code, String name, MenuItem... children) {
        return new MenuItem(code, name, Arrays.asList(children));
    }

    public static final List<MenuItem> ALL = Arrays.asList(
            menu(DASHBOARD, "首页"),
            group("group-my", "我的",
                    menu(MY_ATTENDANCE, "我的考勤"),
                    menu(MY_MESSAGES, "消息通知"),
                    menu(PROFILE, "个人中心")),
            menu(ADMIN_ATTENDANCE, "考勤管理"),
            group("group-notice", "通知管理",
                    menu(ADMIN_NOTICE, "通知发布"),
                    menu(ADMIN_TEMPLATE, "通知模板")),
            group("group-system", "系统管理",
                    menu(ADMIN_DEPT, "部门管理"),
                    menu(ADMIN_ROLE, "角色管理"),
                    menu(ADMIN_USER, "用户管理"),
                    menu(ADMIN_TRANSFER, "导入导出记录"))
    );

    /** 所有叶子菜单权限, 只读. */
    public static List<String> leafCodes() {
        return LEAF_CODES;
    }

    /** 分组节点和未知编码都不是合法权限. */
    public static boolean isLeafCode(String code) {
        return LEAF_CODE_SET.contains(code);
    }

    public static String join(String... codes) {
        return String.join(",", Arrays.asList(codes));
    }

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
