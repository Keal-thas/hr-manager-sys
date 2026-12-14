package com.hrmanager.attendance.excel;

import com.hrmanager.attendance.dto.AttendanceColumn;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 异常处罚清单的全部列, 声明顺序就是模板里的列顺序. 导入校验, 模板和页面列定义都以这里为准.
 */
public enum PenaltyField {

    // 参数: 存储键, 页面列名 (null 表示页面不显示), 模板里是否必填, 最大长度 (0 不限)
    IMPORT_TYPE("导入方式", null, true, 0),
    CODE("编号", "编号", false, 0),
    EMPLOYEE_NO("工号", "工号", true, 0),
    NAME("姓名", "姓名", true, 0),
    DEPARTMENT("部门", "部门", false, 0),
    ISSUE_DATE("开单日期", "开单日期", false, 0),
    EXECUTION_MONTH("执行月份", "执行月份", false, 0),
    PENALTY_KIND("惩罚种类", "惩罚种类", false, 50),
    PENALTY_GRADE("处罚等级", "处罚等级", true, 50),
    PENALTY_LEVEL("处罚层级", "处罚层级", false, 50),
    RULE_DOCUMENT("文件制度", "文件制度", true, 50),
    RULE_CLAUSE("条例条款", "条款条例", true, 50),
    REASON("原因", "原因", true, 50),
    SUGGESTED_DIVISION("建议事业部", "建议事业部", false, 50),
    SUGGESTED_BY("建议人", "建议人", false, 50),
    NO_BONUS_MONTHS("无绩效奖或表现奖月数", "无绩效奖或表现奖月数", false, 0),
    BONUS_POINTS("绩效奖点数", "绩效奖点数", false, 0);

    private final String key;
    private final String title;
    private final boolean required;
    private final int maxLength;

    PenaltyField(String key, String title, boolean required, int maxLength) {
        this.key = key;
        this.title = title;
        this.required = required;
        this.maxLength = maxLength;
    }

    /** 处罚数据 JSON 里的键. */
    public String key() {
        return key;
    }

    boolean isRequired() {
        return required;
    }

    int maxLength() {
        return maxLength;
    }

    /** 模板表头, 必填的带星号. */
    String templateHeader() {
        String header = this == EMPLOYEE_NO ? "员工工号" : key;
        return required ? header + "*" : header;
    }

    /** 给页面用的列定义. */
    public static List<AttendanceColumn> columns() {
        return Arrays.stream(values())
                .filter(field -> Objects.nonNull(field.title))
                .map(field -> new AttendanceColumn(field.key, field.title, null, null))
                .collect(Collectors.toList());
    }

    /** 识别上传文件里的一个表头, 认不出来或已经出现过时返回 null. */
    static String keyOfHeader(String header, Set<String> taken) {
        return Arrays.stream(values())
                .map(PenaltyField::key)
                .filter(key -> header.contains(key) || key.contains(header))
                .findFirst()
                .filter(key -> !taken.contains(key))
                .orElse(null);
    }
}
