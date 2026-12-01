package com.hrmanager.attendance.service;

import com.hrmanager.attendance.dto.AttendanceColumn;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * 考勤和处罚的列定义, Excel 模板和页面共用. 列名和代号来自需求文档附件.
 */
public final class AttendanceColumns {

    private AttendanceColumns() {
    }

    public static final List<AttendanceColumn> ATTENDANCE = Collections.unmodifiableList(Arrays.asList(
            column("工号", "工号", null, null),
            column("姓名", "姓名", null, null),
            column("部门", "部门", null, null),
            column("计资方式", "计资方式", null, null),
            column("工作日缺勤天数", "工作日缺勤天数", "D/Db", null),
            column("加点小时数", "加点小时数", "T/Tb", null),
            column("加班小时数", "加班小时数", "H/Hb", null),
            column("法定节假日加班小时", "法定节假日加班小时", "F/Fb", null),
            column("计资类型变化/计件时应出勤天数", "计资类型变化，计件时应出勤天数", "Ub", null),
            column("实际出勤天数", "实际出勤天数", "CQ", null),
            column("高温天数", "高温天数", "GD", null),
            column("病假天数", "病假天数", "BJ", null),
            column("工伤假天数", "工伤假天数", "GS", null),
            column("福利假天数合计-FL", "福利假天数合计（不含病假、工伤假、妇女节假、年休假）", "FL", null),
            column("福利假天数备注", "福利假天数合计（不含病假、工伤假、妇女节假、年休假）", "备注", null),
            column("入厂之前或离职之后当月工作日天数", "入厂之前或离职之后（含当天）当月工作日天数", "DA", null),
            column("与加班冲抵后的缺勤天数+FL天数+DA", "与加班冲抵后的缺勤天数+FL天数（包括年休等）+DA", "D0", null),
            column("应出勤天数", "应出勤天数", null, null),
            column("已调休天数", "已调休天数", null, null),
            column("本月年休天数", "本月年休天数", null, null),
            column("当月加班调休小时数", "当月加班调休小时数（在后续月补休）", null, null),
            column("旷工天数", "旷工天数", "KG", null),
            column("迟到10分钟含以内", "迟到10分钟含以内", null, null),
            column("早退10分钟含以内", "早退10分钟含以内", null, null),
            column("迟到10-30分钟含", "迟到10-30分钟含", null, null),
            column("早退10-30分钟含", "早退10-30分钟含", null, null),
            column("迟到30分钟以上", "迟到30分钟以上", null, null),
            column("早退30分钟以上", "早退30分钟以上", null, null),
            column("个人原因打卡/签到异常次数", "个人原因打卡/签到异常次数", null, null),
            column("下浮绩效点数(一级)", "下浮绩效点数", null, "一级处罚"),
            column("减少表现奖分数(一级)", "减少表现奖分数", null, "一级处罚"),
            column("下浮绩效点数(其他)", "下浮绩效点数", null, "其他处罚"),
            column("减少表现奖分数(其他)", "减少表现奖分数", null, "其他处罚"),
            column("员工本人签字确认", "员工本人签字确认（本人承诺已认真阅读本表中的内容，明白并认可其中的法律含义）", null, null),
            column("说明", "说明", null, null)));

    public static final List<AttendanceColumn> PENALTY = Collections.unmodifiableList(Arrays.asList(
            column("编号", "编号", null, null),
            column("工号", "工号", null, null),
            column("姓名", "姓名", null, null),
            column("部门", "部门", null, null),
            column("开单日期", "开单日期", null, null),
            column("执行月份", "执行月份", null, null),
            column("惩罚种类", "惩罚种类", null, null),
            column("处罚等级", "处罚等级", null, null),
            column("处罚层级", "处罚层级", null, null),
            column("文件制度", "文件制度", null, null),
            column("条例条款", "条款条例", null, null),
            column("原因", "原因", null, null),
            column("建议事业部", "建议事业部", null, null),
            column("建议人", "建议人", null, null),
            column("无绩效奖或表现奖月数", "无绩效奖或表现奖月数", null, null),
            column("绩效奖点数", "绩效奖点数", null, null)));

    private static AttendanceColumn column(String key, String title, String code, String group) {
        return new AttendanceColumn(key, title, code, group);
    }
}
