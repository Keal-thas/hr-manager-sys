package com.hrmanager.attendance.excel;

import com.hrmanager.attendance.dto.AttendanceColumn;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static com.hrmanager.attendance.excel.AttendanceField.Presence.OPTIONAL;
import static com.hrmanager.attendance.excel.AttendanceField.Presence.REQUIRED;
import static com.hrmanager.attendance.excel.AttendanceField.Type.NUMBER;
import static com.hrmanager.attendance.excel.AttendanceField.Type.TEXT;

/**
 * 考勤清单的全部列, 声明顺序就是模板里的列顺序. 导入校验, 模板, 导出和页面列定义都以这里为准,
 * 增删改列只改这一处. 列名和代号来自需求文档附件.
 */
public enum AttendanceField {

    // 参数: 存储键, 需求里的列名, 代号, 分组, 类型, 是否必填, 最大长度 (0 不限), 表头识别关键字
    EMPLOYEE_NO("工号", "工号", null, null, TEXT, REQUIRED, 0, "工号"),
    NAME("姓名", "姓名", null, null, TEXT, REQUIRED, 0, "姓名"),
    DEPARTMENT("部门", "部门", null, null, TEXT, REQUIRED, 0, "部门"),
    PAY_TYPE("计资方式", "计资方式", null, null, TEXT, REQUIRED, 100, "计资方式"),
    WORKDAY_ABSENCE_DAYS("工作日缺勤天数", "工作日缺勤天数", "D/Db", null, NUMBER, REQUIRED, 0, "工作日缺勤天数"),
    EXTRA_HOURS("加点小时数", "加点小时数", "T/Tb", null, NUMBER, REQUIRED, 0, "加点小时数"),
    OVERTIME_HOURS("加班小时数", "加班小时数", "H/Hb", null, NUMBER, REQUIRED, 0, "加班小时数"),
    HOLIDAY_OVERTIME_HOURS("法定节假日加班小时", "法定节假日加班小时", "F/Fb", null, NUMBER, REQUIRED, 0, "法定节假日加班小时"),
    PIECEWORK_DUE_DAYS("计资类型变化/计件时应出勤天数", "计资类型变化，计件时应出勤天数", "Ub", null, NUMBER, REQUIRED, 0, "计资类型变化"),
    ACTUAL_DAYS("实际出勤天数", "实际出勤天数", "CQ", null, NUMBER, REQUIRED, 0, "实际出勤天数"),
    HEAT_DAYS("高温天数", "高温天数", "GD", null, NUMBER, REQUIRED, 0, "高温天数"),
    SICK_DAYS("病假天数", "病假天数", "BJ", null, NUMBER, REQUIRED, 0, "病假天数"),
    INJURY_DAYS("工伤假天数", "工伤假天数", "GS", null, NUMBER, REQUIRED, 0, "工伤假天数"),
    WELFARE_DAYS("福利假天数合计-FL", "福利假天数合计（不含病假、工伤假、妇女节假、年休假）", "FL", null, NUMBER, REQUIRED, 0, "福利假天数合计"),
    WELFARE_REMARK("福利假天数备注", "福利假天数合计（不含病假、工伤假、妇女节假、年休假）", "备注", null, TEXT, OPTIONAL, 100, "福利假天数备注"),
    NOT_EMPLOYED_DAYS("入厂之前或离职之后当月工作日天数", "入厂之前或离职之后（含当天）当月工作日天数", "DA", null, NUMBER, REQUIRED, 0, "入厂之前"),
    NET_ABSENCE_DAYS("与加班冲抵后的缺勤天数+FL天数+DA", "与加班冲抵后的缺勤天数+FL天数（包括年休等）+DA", "D0", null, NUMBER, REQUIRED, 0, "与加班冲抵"),
    DUE_DAYS("应出勤天数", "应出勤天数", null, null, NUMBER, REQUIRED, 0, "应出勤天数"),
    USED_REST_DAYS("已调休天数", "已调休天数", null, null, NUMBER, REQUIRED, 0, "已调休天数"),
    ANNUAL_LEAVE_DAYS("本月年休天数", "本月年休天数", null, null, NUMBER, REQUIRED, 0, "本月年休天数"),
    REST_HOURS("当月加班调休小时数", "当月加班调休小时数（在后续月补休）", null, null, NUMBER, REQUIRED, 0, "加班调休小时数"),
    ABSENTEEISM_DAYS("旷工天数", "旷工天数", "KG", null, NUMBER, REQUIRED, 0, "旷工天数"),
    LATE_WITHIN_10("迟到10分钟含以内", "迟到10分钟含以内", null, null, NUMBER, REQUIRED, 0, "迟到10分钟"),
    EARLY_WITHIN_10("早退10分钟含以内", "早退10分钟含以内", null, null, NUMBER, REQUIRED, 0, "早退10分钟"),
    LATE_10_TO_30("迟到10-30分钟含", "迟到10-30分钟含", null, null, NUMBER, REQUIRED, 0, "迟到10-30"),
    EARLY_10_TO_30("早退10-30分钟含", "早退10-30分钟含", null, null, NUMBER, REQUIRED, 0, "早退10-30"),
    LATE_OVER_30("迟到30分钟以上", "迟到30分钟以上", null, null, NUMBER, REQUIRED, 0, "迟到30分钟以上"),
    EARLY_OVER_30("早退30分钟以上", "早退30分钟以上", null, null, NUMBER, REQUIRED, 0, "早退30分钟以上"),
    PUNCH_ERRORS("个人原因打卡/签到异常次数", "个人原因打卡/签到异常次数", null, null, NUMBER, REQUIRED, 0, "个人原因"),
    MAJOR_PERFORMANCE_POINTS("下浮绩效点数(一级)", "下浮绩效点数", null, "一级处罚", NUMBER, REQUIRED, 0, "下浮绩效点数"),
    MAJOR_BONUS_SCORE("减少表现奖分数(一级)", "减少表现奖分数", null, "一级处罚", NUMBER, REQUIRED, 0, "减少表现奖分数"),
    OTHER_PERFORMANCE_POINTS("下浮绩效点数(其他)", "下浮绩效点数", null, "其他处罚", NUMBER, REQUIRED, 0, "下浮绩效点数"),
    OTHER_BONUS_SCORE("减少表现奖分数(其他)", "减少表现奖分数", null, "其他处罚", NUMBER, REQUIRED, 0, "减少表现奖分数"),
    SIGNATURE("员工本人签字确认", "员工本人签字确认（本人承诺已认真阅读本表中的内容，明白并认可其中的法律含义）", null, null, TEXT, OPTIONAL, 0, "签字确认"),
    REMARK("说明", "说明", null, null, TEXT, OPTIONAL, 2000, "说明");

    public enum Type {
        TEXT, NUMBER
    }

    public enum Presence {
        REQUIRED, OPTIONAL
    }

    private final String key;
    private final String title;
    private final String code;
    private final String group;
    private final Type type;
    private final Presence presence;
    private final int maxLength;
    private final String keyword;

    AttendanceField(String key, String title, String code, String group, Type type, Presence presence,
                    int maxLength, String keyword) {
        this.key = key;
        this.title = title;
        this.code = code;
        this.group = group;
        this.type = type;
        this.presence = presence;
        this.maxLength = maxLength;
        this.keyword = keyword;
    }

    /** 考勤数据 JSON 里的键. */
    public String key() {
        return key;
    }

    String title() {
        return title;
    }

    String code() {
        return code;
    }

    String group() {
        return group;
    }

    boolean isNumber() {
        return type == NUMBER;
    }

    boolean isRequired() {
        return presence == REQUIRED;
    }

    int maxLength() {
        return maxLength;
    }

    /** 全部存储键, 顺序同模板. */
    public static String[] keys() {
        return Arrays.stream(values()).map(AttendanceField::key).toArray(String[]::new);
    }

    /** 给页面用的列定义. */
    public static List<AttendanceColumn> columns() {
        return Arrays.stream(values())
                .map(field -> new AttendanceColumn(field.key, field.title, field.code, field.group))
                .collect(Collectors.toList());
    }

    /**
     * 识别上传文件里的一个表头.
     *
     * @param header 去掉空白和星号后的表头文字
     * @param taken  前面的列已经占用的存储键; 同名列 (如两个"下浮绩效点数") 按出现顺序依次对应
     * @return 存储键, 认不出来时返回 null
     */
    static String keyOfHeader(String header, Set<String> taken) {
        for (AttendanceField field : values()) {
            if (field.matches(header)) {
                return Arrays.stream(values())
                        .filter(same -> same.keyword.equals(field.keyword) && !taken.contains(same.key))
                        .map(AttendanceField::key)
                        .findFirst()
                        .orElse(null);
            }
        }
        return null;
    }

    private boolean matches(String header) {
        boolean welfareRemarkHeader = header.contains("福利假天数合计") && header.contains("备注");
        if (this == WELFARE_REMARK) {
            // 模板里备注列可能只写了"备注"
            return header.contains(keyword) || header.equals("备注") || welfareRemarkHeader;
        }
        if (this == WELFARE_DAYS) {
            return header.contains(keyword) && !welfareRemarkHeader;
        }
        return header.contains(keyword);
    }
}
