package com.hrmanager.dept.service;

import com.hrmanager.common.BusinessException;

import java.util.List;

/**
 * 部门编码: 10 位数字, 每级占 2 位, 最多 5 级, 没用到的位补 0.
 * 例如一级部门 0100000000, 它下面的第二个二级部门 0102000000.
 */
final class DepartmentCode {

    static final int MAX_LEVEL = 5;

    private static final int DIGITS_PER_LEVEL = 2;
    private static final int LENGTH = MAX_LEVEL * DIGITS_PER_LEVEL;
    private static final int MAX_NUMBER = 99;

    private DepartmentCode() {
    }

    /**
     * 同级里最大的序号加一.
     *
     * @param parentCode   上级编码, 一级部门传 null
     * @param level        新部门的级别, 从 1 开始
     * @param siblingCodes 同一上级下现有部门的编码
     */
    static String next(String parentCode, int level, List<String> siblingCodes) {
        int start = (level - 1) * DIGITS_PER_LEVEL;
        int next = siblingCodes.stream()
                .mapToInt(code -> Integer.parseInt(code.substring(start, start + DIGITS_PER_LEVEL)))
                .max()
                .orElse(0) + 1;
        if (next > MAX_NUMBER) {
            throw new BusinessException(parentCode == null ? "一级部门数量已满" : "该层级部门数量已满");
        }
        StringBuilder code = new StringBuilder(parentCode == null ? "" : parentCode.substring(0, start));
        code.append(String.format("%02d", next));
        while (code.length() < LENGTH) {
            code.append('0');
        }
        return code.toString();
    }
}
