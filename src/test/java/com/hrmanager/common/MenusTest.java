package com.hrmanager.common;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MenusTest {

    @Test
    void menuTreeHasGroupsAndLeafMenus() {
        List<String> topCodes = Menus.ALL.stream().map(MenuItem::getCode).collect(Collectors.toList());
        assertEquals(Arrays.asList("dashboard", "group-my", "admin-attendance", "group-notice", "group-system"), topCodes);

        assertEquals(Arrays.asList("my-attendance", "my-messages", "profile"), childCodes("group-my"));
        assertEquals(Arrays.asList("admin-notice", "admin-template"), childCodes("group-notice"));
        assertEquals(Arrays.asList("admin-dept", "admin-role", "admin-user", "admin-transfer"), childCodes("group-system"));
    }

    @Test
    void permissionsFilterTreeAndDropEmptyGroups() {
        Set<String> employeePermissions = new HashSet<>(Arrays.asList(
                "dashboard", "my-attendance", "my-messages", "profile"));
        List<MenuItem> employeeMenus = Menus.forPermissions(employeePermissions);
        assertEquals(Arrays.asList("dashboard", "group-my"), employeeMenus.stream()
                .map(MenuItem::getCode).collect(Collectors.toList()));
        assertEquals(3, find(employeeMenus, "group-my").getChildren().size());

        Set<String> hrPermissions = new HashSet<>(Arrays.asList(
                "dashboard", "my-attendance", "my-messages", "profile", "admin-attendance",
                "admin-notice", "admin-template", "admin-dept", "admin-user"));
        List<MenuItem> hrMenus = Menus.forPermissions(hrPermissions);
        assertEquals(Arrays.asList("dashboard", "group-my", "admin-attendance", "group-notice", "group-system"),
                hrMenus.stream().map(MenuItem::getCode).collect(Collectors.toList()));
        assertEquals(Arrays.asList("admin-notice", "admin-template"), childCodes(hrMenus, "group-notice"));
        assertEquals(Arrays.asList("admin-dept", "admin-user"), childCodes(hrMenus, "group-system"));

        Set<String> allPermissions = new HashSet<>(Arrays.asList(
                "dashboard", "my-attendance", "my-messages", "profile", "admin-attendance",
                "admin-notice", "admin-template", "admin-dept", "admin-role", "admin-user", "admin-transfer"));
        assertEquals(Menus.ALL, Menus.forPermissions(allPermissions));
        Set<String> wildcard = new HashSet<>();
        wildcard.add("*");
        assertEquals(Menus.ALL, Menus.forPermissions(wildcard));
    }

    @Test
    void groupCodeAloneDoesNotUnlockChildren() {
        Set<String> onlyGroup = new HashSet<>();
        onlyGroup.add("group-my");
        assertTrue(Menus.forPermissions(onlyGroup).isEmpty());
    }

    private List<String> childCodes(String groupCode) {
        return childCodes(Menus.ALL, groupCode);
    }

    private List<String> childCodes(List<MenuItem> menus, String groupCode) {
        return find(menus, groupCode).getChildren().stream().map(MenuItem::getCode).collect(Collectors.toList());
    }

    private MenuItem find(List<MenuItem> menus, String code) {
        return menus.stream().filter(item -> code.equals(item.getCode())).findFirst()
                .orElseThrow(() -> new AssertionError("menu not found: " + code));
    }
}
