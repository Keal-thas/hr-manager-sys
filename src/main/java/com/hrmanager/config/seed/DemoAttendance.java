package com.hrmanager.config.seed;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hrmanager.attendance.entity.AttendanceBatch;
import com.hrmanager.attendance.entity.AttendancePenalty;
import com.hrmanager.attendance.entity.AttendanceRecord;
import com.hrmanager.attendance.entity.AttendanceStatus;
import com.hrmanager.attendance.entity.PenaltyImportType;
import com.hrmanager.attendance.entity.UploadMode;
import com.hrmanager.attendance.excel.AttendanceField;
import com.hrmanager.attendance.excel.PenaltyField;
import com.hrmanager.attendance.mapper.AttendanceBatchMapper;
import com.hrmanager.attendance.mapper.AttendancePenaltyMapper;
import com.hrmanager.attendance.mapper.AttendanceRecordMapper;
import com.hrmanager.attendance.service.SignatureStorage;
import com.hrmanager.common.PublishStatus;
import com.hrmanager.dept.service.DepartmentService;
import com.hrmanager.notice.entity.MessageType;
import com.hrmanager.user.entity.SysUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** 生成演示用的月度考勤批次, 明细, 处罚和签名. */
@Component
@RequiredArgsConstructor
public class DemoAttendance {

    /** 惩罚种类, 处罚等级, 处罚层级, 文件制度, 条例条款, 原因, 绩效奖点数 */
    private static final String[][] PENALTIES = {
            {"考勤违纪", "三级", "部门", "员工考勤管理制度", "第5.2条", "当月旷工", "30"},
            {"考勤违纪", "四级", "部门", "员工考勤管理制度", "第5.1条", "迟到超过30分钟", "10"},
            {"现场纪律", "四级", "车间", "员工行为规范", "第3.4条", "未按要求穿戴劳保用品", "10"},
            {"现场纪律", "三级", "部门", "员工行为规范", "第3.7条", "工作时间擅自离岗", "20"},
            {"信息安全", "二级", "事业部", "信息安全管理规定", "第4.3条", "违规使用外部存储设备", "50"}
    };

    private final AttendanceBatchMapper batchMapper;
    private final AttendanceRecordMapper recordMapper;
    private final AttendancePenaltyMapper penaltyMapper;
    private final SignatureStorage signatureStorage;
    private final DepartmentService departmentService;
    private final DemoMessageWriter messageWriter;
    private final ObjectMapper objectMapper;

    void createAttendance(List<SysUser> users, Long publisherId, int months, DemoRandom random) throws IOException {
        Map<Long, String> departmentNames = departmentService.nameMap();
        YearMonth current = YearMonth.now();
        List<AttendanceBatch> batches = new ArrayList<>();
        for (int back = months - 1; back >= 0; back--) {
            batches.add(batch(current.minusMonths(back), publisherId));
        }

        for (AttendanceBatch batch : batches) {
            YearMonth month = YearMonth.of(batch.getBatchYear(), batch.getBatchMonth());
            boolean latest = month.equals(current);
            Set<String> existing = recordMapper.selectList(Wrappers.<AttendanceRecord>lambdaQuery()
                            .select(AttendanceRecord::getEmployeeNo)
                            .eq(AttendanceRecord::getBatchId, batch.getId()))
                    .stream().map(AttendanceRecord::getEmployeeNo).collect(Collectors.toSet());
            for (SysUser user : users) {
                if (existing.contains(user.getEmployeeNo())) {
                    continue;
                }
                // 少量历史月份故意缺记录, 模拟真实数据中的空缺
                if (!latest && random.chance(1)) {
                    continue;
                }
                record(batch, month, latest, user, departmentNames.get(user.getDepartmentId()), random);
            }
        }
    }

    private AttendanceBatch batch(YearMonth month, Long publisherId) {
        AttendanceBatch batch = batchMapper.selectOne(Wrappers.<AttendanceBatch>lambdaQuery()
                .eq(AttendanceBatch::getBatchYear, month.getYear())
                .eq(AttendanceBatch::getBatchMonth, month.getMonthValue())
                .last("limit 1"));
        if (batch != null) {
            return batch;
        }
        batch = new AttendanceBatch();
        batch.setBatchYear(month.getYear());
        batch.setBatchMonth(month.getMonthValue());
        batch.setStatus(PublishStatus.PUBLISHED);
        batch.setUploadMode(UploadMode.NEW);
        batch.setCreatedBy(publisherId);
        batch.setCreatedAt(publishTime(month));
        batch.setPublishedAt(publishTime(month));
        batchMapper.insert(batch);
        return batch;
    }

    private void record(AttendanceBatch batch, YearMonth month, boolean latest, SysUser user,
                        String departmentName, DemoRandom random) throws IOException {
        LocalDateTime publishedAt = publishTime(month);
        int roll = random.between(0, 99);
        // 历史月份大多已确认, 最新月份三种状态都有
        AttendanceStatus status = roll < (latest ? 50 : 92) ? AttendanceStatus.CONFIRMED
                : roll < (latest ? 75 : 96) ? AttendanceStatus.READ : AttendanceStatus.UNREAD;
        String[] penalty = random.chance(latest ? 8 : 4) ? PENALTIES[random.between(0, PENALTIES.length - 1)] : null;

        AttendanceRecord record = new AttendanceRecord();
        record.setBatchId(batch.getId());
        record.setEmployeeNo(user.getEmployeeNo());
        record.setUserId(user.getId());
        record.setName(user.getName());
        record.setDepartmentName(departmentName);
        record.setStatus(status);
        record.setDataJson(objectMapper.writeValueAsString(
                attendanceData(month, user, departmentName, penalty, random)));
        record.setAgree(status == AttendanceStatus.CONFIRMED);
        if (status == AttendanceStatus.CONFIRMED) {
            // 最新月份保留签名图片; 更早历史只随机保留少量, 避免演示数据生成太多对象存储文件
            if (latest || random.chance(1)) {
                record.setSignatureKey(signatureStorage.save(signature(random), "image/png"));
            }
            record.setSignatureTime(notAfterNow(publishedAt.plusHours(random.between(1, 72))));
        }
        record.setCreatedAt(publishedAt);
        record.setUpdatedAt(publishedAt);
        recordMapper.insert(record);

        if (penalty != null) {
            penalty(batch, month, user, departmentName, penalty, random);
        }
        messageWriter.write(user.getId(), MessageType.ATTENDANCE, "考勤通知",
                user.getName() + "您好，您" + month.getYear() + "年" + month.getMonthValue()
                        + "月的考勤已生成，请尽快前往员工自助-我的考勤中签收，若有疑问请联系人事部门。",
                batch.getId(), status != AttendanceStatus.UNREAD, publishedAt);
    }

    private Map<String, String> attendanceData(YearMonth month, SysUser user, String departmentName,
                                               String[] penalty, DemoRandom random) {
        int workdays = workdays(month);
        boolean piecework = random.chance(20);
        int sick = random.chance(8) ? random.between(1, 3) : 0;
        int annual = random.chance(12) ? random.between(1, 2) : 0;
        int injury = random.chance(1) ? random.between(1, 5) : 0;
        int welfare = random.chance(3) ? random.between(1, 3) : 0;
        int absenteeism = penalty != null && "当月旷工".equals(penalty[5]) ? 1 : 0;
        int absence = sick + annual + injury + welfare + absenteeism;
        int rest = random.chance(10) ? 1 : 0;
        String points = penalty == null ? "0" : penalty[6];

        Map<String, String> data = new LinkedHashMap<>();
        put(data, AttendanceField.EMPLOYEE_NO, user.getEmployeeNo());
        put(data, AttendanceField.NAME, user.getName());
        put(data, AttendanceField.DEPARTMENT, departmentName);
        put(data, AttendanceField.PAY_TYPE, piecework ? "计件" : "月薪");
        put(data, AttendanceField.WORKDAY_ABSENCE_DAYS, String.valueOf(absence));
        put(data, AttendanceField.EXTRA_HOURS, halves(60, 40, random));
        put(data, AttendanceField.OVERTIME_HOURS, halves(45, 48, random));
        put(data, AttendanceField.HOLIDAY_OVERTIME_HOURS, random.chance(5) ? "8" : "0");
        put(data, AttendanceField.PIECEWORK_DUE_DAYS, piecework ? String.valueOf(workdays) : "0");
        put(data, AttendanceField.ACTUAL_DAYS, String.valueOf(workdays - absence - rest));
        put(data, AttendanceField.HEAT_DAYS, month.getMonthValue() >= 6 && month.getMonthValue() <= 9
                ? String.valueOf(random.between(0, 15)) : "0");
        put(data, AttendanceField.SICK_DAYS, String.valueOf(sick));
        put(data, AttendanceField.INJURY_DAYS, String.valueOf(injury));
        put(data, AttendanceField.WELFARE_DAYS, String.valueOf(welfare));
        put(data, AttendanceField.WELFARE_REMARK, welfare > 0 ? random.pick(Arrays.asList("婚假", "陪产假", "丧假")) : "");
        put(data, AttendanceField.NOT_EMPLOYED_DAYS, "0");
        put(data, AttendanceField.NET_ABSENCE_DAYS, String.valueOf(absence));
        put(data, AttendanceField.DUE_DAYS, String.valueOf(workdays));
        put(data, AttendanceField.USED_REST_DAYS, String.valueOf(rest));
        put(data, AttendanceField.ANNUAL_LEAVE_DAYS, String.valueOf(annual));
        put(data, AttendanceField.REST_HOURS, random.chance(10) ? "8" : "0");
        put(data, AttendanceField.ABSENTEEISM_DAYS, String.valueOf(absenteeism));
        put(data, AttendanceField.LATE_WITHIN_10, occasional(12, random));
        put(data, AttendanceField.EARLY_WITHIN_10, occasional(5, random));
        put(data, AttendanceField.LATE_10_TO_30, occasional(5, random));
        put(data, AttendanceField.EARLY_10_TO_30, occasional(2, random));
        put(data, AttendanceField.LATE_OVER_30, penalty != null && "迟到超过30分钟".equals(penalty[5]) ? "1" : "0");
        put(data, AttendanceField.EARLY_OVER_30, "0");
        put(data, AttendanceField.PUNCH_ERRORS, occasional(10, random));
        put(data, AttendanceField.MAJOR_PERFORMANCE_POINTS, "0");
        put(data, AttendanceField.MAJOR_BONUS_SCORE, "0");
        put(data, AttendanceField.OTHER_PERFORMANCE_POINTS, points);
        put(data, AttendanceField.OTHER_BONUS_SCORE, "0");
        put(data, AttendanceField.SIGNATURE, "");
        put(data, AttendanceField.REMARK, absenteeism > 0 ? "旷工记录如有异议请联系人事部门" : "");
        return data;
    }

    private void penalty(AttendanceBatch batch, YearMonth month, SysUser user, String departmentName,
                         String[] item, DemoRandom random) throws IOException {
        Map<String, String> data = new LinkedHashMap<>();
        put(data, PenaltyField.IMPORT_TYPE, "新增");
        put(data, PenaltyField.CODE, "");
        put(data, PenaltyField.EMPLOYEE_NO, user.getEmployeeNo());
        put(data, PenaltyField.NAME, user.getName());
        put(data, PenaltyField.DEPARTMENT, departmentName);
        // 当月的开单日期不能晚于今天
        int lastDay = month.equals(YearMonth.now()) ? LocalDate.now().getDayOfMonth() : month.lengthOfMonth();
        put(data, PenaltyField.ISSUE_DATE, month.atDay(random.between(1, lastDay)).toString());
        put(data, PenaltyField.EXECUTION_MONTH, month.toString());
        put(data, PenaltyField.PENALTY_KIND, item[0]);
        put(data, PenaltyField.PENALTY_GRADE, item[1]);
        put(data, PenaltyField.PENALTY_LEVEL, item[2]);
        put(data, PenaltyField.RULE_DOCUMENT, item[3]);
        put(data, PenaltyField.RULE_CLAUSE, item[4]);
        put(data, PenaltyField.REASON, item[5]);
        put(data, PenaltyField.SUGGESTED_DIVISION, random.pick(Arrays.asList("第一事业部", "第二事业部", "第三事业部")));
        put(data, PenaltyField.SUGGESTED_BY, random.personName());
        put(data, PenaltyField.NO_BONUS_MONTHS, random.chance(10) ? "1" : "0");
        put(data, PenaltyField.BONUS_POINTS, item[6]);

        AttendancePenalty penalty = new AttendancePenalty();
        penalty.setBatchId(batch.getId());
        penalty.setImportType(PenaltyImportType.NEW);
        penalty.setCode(user.getEmployeeNo() + String.format("%02d001", month.getMonthValue()));
        penalty.setEmployeeNo(user.getEmployeeNo());
        penalty.setName(user.getName());
        penalty.setDepartmentName(departmentName);
        penalty.setDataJson(objectMapper.writeValueAsString(data));
        penalty.setCreatedAt(publishTime(month));
        penaltyMapper.insert(penalty);
    }

    private void put(Map<String, String> data, AttendanceField field, String value) {
        data.put(field.key(), value);
    }

    private void put(Map<String, String> data, PenaltyField field, String value) {
        data.put(field.key(), value);
    }

    /** 随手画一条曲线当作手写签名. */
    private byte[] signature(DemoRandom random) throws IOException {
        BufferedImage image = new BufferedImage(240, 80, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        graphics.setColor(Color.BLACK);
        graphics.setStroke(new BasicStroke(2f));
        int x = 20;
        int y = 40;
        for (int i = 0; i < 12; i++) {
            int nextX = x + random.between(8, 24);
            int nextY = random.between(15, 65);
            graphics.drawLine(x, y, nextX, nextY);
            x = nextX;
            y = nextY;
        }
        graphics.dispose();
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(image, "png", output);
        return output.toByteArray();
    }

    /** 次月 2 日发布, 当月批次不晚于现在. */
    private LocalDateTime publishTime(YearMonth month) {
        return notAfterNow(month.plusMonths(1).atDay(2).atTime(9, 0));
    }

    private LocalDateTime notAfterNow(LocalDateTime time) {
        LocalDateTime now = LocalDateTime.now();
        return time.isAfter(now) ? now : time;
    }

    private int workdays(YearMonth month) {
        int count = 0;
        for (int day = 1; day <= month.lengthOfMonth(); day++) {
            LocalDate date = month.atDay(day);
            if (date.getDayOfWeek() != DayOfWeek.SATURDAY && date.getDayOfWeek() != DayOfWeek.SUNDAY) {
                count++;
            }
        }
        return count;
    }

    private String halves(int percent, int maxHalves, DemoRandom random) {
        if (!random.chance(percent)) {
            return "0";
        }
        int value = random.between(1, maxHalves);
        return value % 2 == 0 ? String.valueOf(value / 2) : value / 2 + ".5";
    }

    private String occasional(int percent, DemoRandom random) {
        return random.chance(percent) ? String.valueOf(random.between(1, 3)) : "0";
    }
}
