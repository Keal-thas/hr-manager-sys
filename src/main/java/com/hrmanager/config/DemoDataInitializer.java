package com.hrmanager.config;

import com.hrmanager.notice.entity.NoticeTarget;
import com.hrmanager.notice.entity.MessageType;
import com.hrmanager.dept.entity.DepartmentStatus;
import com.hrmanager.common.PublishStatus;
import com.hrmanager.common.EnableStatus;
import com.hrmanager.attendance.entity.PenaltyImportType;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hrmanager.attendance.entity.AttendanceBatch;
import com.hrmanager.attendance.entity.AttendancePenalty;
import com.hrmanager.attendance.entity.AttendanceRecord;
import com.hrmanager.attendance.entity.AttendanceStatus;
import com.hrmanager.attendance.entity.UploadMode;
import com.hrmanager.attendance.mapper.AttendanceBatchMapper;
import com.hrmanager.attendance.mapper.AttendancePenaltyMapper;
import com.hrmanager.attendance.mapper.AttendanceRecordMapper;
import com.hrmanager.attendance.service.SignatureStorage;
import com.hrmanager.dept.entity.SysDepartment;
import com.hrmanager.dept.mapper.SysDepartmentMapper;
import com.hrmanager.dept.dto.DepartmentSaveRequest;
import com.hrmanager.dept.service.DepartmentService;
import com.hrmanager.notice.entity.MessageNotice;
import com.hrmanager.notice.entity.NoticeTemplate;
import com.hrmanager.notice.entity.SysMessage;
import com.hrmanager.notice.mapper.MessageNoticeMapper;
import com.hrmanager.notice.mapper.NoticeTemplateMapper;
import com.hrmanager.notice.mapper.SysMessageMapper;
import com.hrmanager.role.entity.SysRole;
import com.hrmanager.role.mapper.SysRoleMapper;
import com.hrmanager.user.entity.SysUser;
import com.hrmanager.user.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.datafaker.Faker;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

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
import java.util.Locale;
import java.util.Map;
import java.util.Random;

/**
 * 本地演示用的批量模拟数据, 在基础种子之后执行. 只生成一次; 固定随机种子, 结果可复现.
 */
@Slf4j
@Component
@Order(2)
@Profile("!prod")
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "hrms.seed", name = "demo", havingValue = "true")
public class DemoDataInitializer implements CommandLineRunner {

    private static final int EMPLOYEES = 500;
    private static final int MONTHS = 6;
    private static final int FIRST_EMPLOYEE_NO = 20001;
    private static final String PASSWORD = "Emp123456";

    /** 一级部门及其下级, 已存在的同名部门直接复用. */
    private static final String[][] DEPARTMENTS = {
            {"信息科技部", "研发中心", "运维组", "数据组"},
            {"人力资源部", "人事服务组", "招聘组", "薪酬组"},
            {"财务部", "会计组", "资金组"},
            {"生产制造部", "一车间", "二车间", "设备组"},
            {"品质部", "来料检验组", "过程检验组"},
            {"采购部", "物料采购组", "供应商管理组"},
            {"市场部", "国内业务组", "海外业务组"}
    };

    /** 惩罚种类, 处罚等级, 处罚层级, 文件制度, 条例条款, 原因, 绩效奖点数 */
    private static final String[][] PENALTIES = {
            {"考勤违纪", "三级", "部门", "员工考勤管理制度", "第5.2条", "当月旷工", "30"},
            {"考勤违纪", "四级", "部门", "员工考勤管理制度", "第5.1条", "迟到超过30分钟", "10"},
            {"现场纪律", "四级", "车间", "员工行为规范", "第3.4条", "未按要求穿戴劳保用品", "10"},
            {"现场纪律", "三级", "部门", "员工行为规范", "第3.7条", "工作时间擅自离岗", "20"},
            {"信息安全", "二级", "事业部", "信息安全管理规定", "第4.3条", "违规使用外部存储设备", "50"}
    };

    private static final String[][] NOTICES = {
            {"节假日放假安排通知", "请各部门提前做好工作交接和值班安排。"},
            {"考勤签收提醒", "请在考勤发布后三个工作日内完成签收。"},
            {"消防安全演练通知", "本周五下午组织消防演练, 请按指定路线疏散。"},
            {"年度体检安排", "请按部门批次前往指定地点体检。"},
            {"信息安全培训通知", "全体员工需在月底前完成线上培训。"},
            {"高温作业防护提醒", "高温时段注意补水和轮换休息。"},
            {"食堂营业时间调整", "自下周起晚餐供应时间延长半小时。"},
            {"班车线路变更通知", "部分班车站点有调整, 请留意最新线路。"}
    };

    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysDepartmentMapper departmentMapper;
    private final DepartmentService departmentService;
    private final AttendanceBatchMapper batchMapper;
    private final AttendanceRecordMapper recordMapper;
    private final SignatureStorage signatureStorage;
    private final AttendancePenaltyMapper penaltyMapper;
    private final MessageNoticeMapper noticeMapper;
    private final NoticeTemplateMapper templateMapper;
    private final SysMessageMapper messageMapper;
    private final PasswordEncoder passwordEncoder;
    private final ObjectMapper objectMapper;

    private final Random random = new Random(20260101L);
    private final Faker faker = new Faker(Locale.CHINA, random);

    @Override
    @Transactional
    public void run(String... args) throws Exception {
        if (userMapper.selectCount(Wrappers.<SysUser>lambdaQuery()
                .eq(SysUser::getEmployeeNo, String.valueOf(FIRST_EMPLOYEE_NO))) > 0) {
            return;
        }
        SysRole employeeRole = roleMapper.selectOne(Wrappers.<SysRole>lambdaQuery()
                .eq(SysRole::getCode, "EMPLOYEE"));
        if (employeeRole == null) {
            log.warn("demo data skipped: role EMPLOYEE not found");
            return;
        }
        createEmployees(employeeRole.getId(), createDepartments());

        List<SysUser> users = userMapper.selectList(Wrappers.<SysUser>lambdaQuery()
                .eq(SysUser::getStatus, EnableStatus.ACTIVE)
                .orderByAsc(SysUser::getEmployeeNo));
        Long publisherId = users.get(0).getId();
        createAttendance(users, publisherId);
        createNotices(users, publisherId);
        log.info("demo data created: {} employees ({}-{}), {} months of attendance, password={}",
                EMPLOYEES, FIRST_EMPLOYEE_NO, FIRST_EMPLOYEE_NO + EMPLOYEES - 1, MONTHS, PASSWORD);
    }

    /** 返回叶子部门 id, 员工分配到这些部门. */
    private List<Long> createDepartments() {
        List<Long> leaves = new ArrayList<>();
        for (String[] group : DEPARTMENTS) {
            SysDepartment root = department(null, group[0]);
            for (int i = 1; i < group.length; i++) {
                leaves.add(department(root.getId(), group[i]).getId());
            }
        }
        return leaves;
    }

    private SysDepartment department(Long parentId, String name) {
        SysDepartment existing = departmentMapper.selectOne(Wrappers.<SysDepartment>lambdaQuery()
                .eq(SysDepartment::getName, name)
                .eq(SysDepartment::getStatus, DepartmentStatus.ACTIVE)
                .isNull(parentId == null, SysDepartment::getParentId)
                .eq(parentId != null, SysDepartment::getParentId, parentId)
                .last("limit 1"));
        if (existing != null) {
            return existing;
        }
        DepartmentSaveRequest body = new DepartmentSaveRequest();
        body.setName(name);
        body.setParentId(parentId);
        return departmentService.create(body);
    }

    private void createEmployees(Long roleId, List<Long> departmentIds) {
        // BCrypt 较慢, 演示账号共用一次加密结果
        String password = passwordEncoder.encode(PASSWORD);
        for (int i = 0; i < EMPLOYEES; i++) {
            String employeeNo = String.valueOf(FIRST_EMPLOYEE_NO + i);
            SysUser user = new SysUser();
            user.setEmployeeNo(employeeNo);
            user.setName(faker.name().lastName() + faker.name().firstName());
            user.setPassword(password);
            user.setInitialPassword(password);
            user.setDepartmentId(pick(departmentIds));
            user.setRoleId(roleId);
            user.setPhone(faker.phoneNumber().cellPhone());
            user.setEmail(employeeNo + "@example.com");
            user.setStatus(chance(3) ? EnableStatus.DISABLED : EnableStatus.ACTIVE);
            user.setMustChangePassword(false);
            user.setFailedAttempts(0);
            LocalDateTime createdAt = LocalDateTime.now().minusDays(between(MONTHS * 31, 1500));
            user.setCreatedAt(createdAt);
            user.setUpdatedAt(createdAt);
            userMapper.insert(user);
        }
    }

    private void createAttendance(List<SysUser> users, Long publisherId) throws IOException {
        Map<Long, String> departmentNames = departmentService.nameMap();
        YearMonth current = YearMonth.now();
        List<AttendanceBatch> batches = new ArrayList<>();
        for (int back = MONTHS - 1; back >= 0; back--) {
            batches.add(batch(current.minusMonths(back), publisherId));
        }

        for (AttendanceBatch batch : batches) {
            YearMonth month = YearMonth.of(batch.getBatchYear(), batch.getBatchMonth());
            boolean latest = month.equals(current);
            for (SysUser user : users) {
                if (recordMapper.selectCount(Wrappers.<AttendanceRecord>lambdaQuery()
                        .eq(AttendanceRecord::getBatchId, batch.getId())
                        .eq(AttendanceRecord::getUserId, user.getId())) > 0) {
                    continue;
                }
                record(batch, month, latest, user, departmentNames.get(user.getDepartmentId()));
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

    private void record(AttendanceBatch batch, YearMonth month, boolean latest, SysUser user, String departmentName)
            throws IOException {
        LocalDateTime publishedAt = publishTime(month);
        int roll = random.nextInt(100);
        // 历史月份大多已确认, 最新月份三种状态都有
        AttendanceStatus status = roll < (latest ? 50 : 92) ? AttendanceStatus.CONFIRMED
                : roll < (latest ? 75 : 96) ? AttendanceStatus.READ : AttendanceStatus.UNREAD;
        String[] penalty = chance(latest ? 8 : 4) ? PENALTIES[random.nextInt(PENALTIES.length)] : null;

        AttendanceRecord record = new AttendanceRecord();
        record.setBatchId(batch.getId());
        record.setEmployeeNo(user.getEmployeeNo());
        record.setUserId(user.getId());
        record.setName(user.getName());
        record.setDepartmentName(departmentName);
        record.setStatus(status);
        record.setDataJson(objectMapper.writeValueAsString(
                attendanceData(month, user, departmentName, penalty)));
        record.setAgree(status == AttendanceStatus.CONFIRMED);
        if (status == AttendanceStatus.CONFIRMED) {
            record.setSignatureKey(signatureStorage.save(signature(), "image/png"));
            record.setSignatureTime(notAfterNow(publishedAt.plusHours(between(1, 72))));
        }
        record.setCreatedAt(publishedAt);
        record.setUpdatedAt(publishedAt);
        recordMapper.insert(record);

        if (penalty != null) {
            penalty(batch, month, user, departmentName, penalty);
        }
        message(user.getId(), MessageType.ATTENDANCE, "考勤通知",
                user.getName() + "您好，您" + month.getYear() + "年" + month.getMonthValue()
                        + "月的考勤已生成，请尽快前往员工自助-我的考勤中签收，若有疑问请联系人事部门。",
                batch.getId(), status != AttendanceStatus.UNREAD, publishedAt);
    }

    private Map<String, String> attendanceData(YearMonth month, SysUser user, String departmentName, String[] penalty) {
        int workdays = workdays(month);
        boolean piecework = chance(20);
        int sick = chance(8) ? between(1, 3) : 0;
        int annual = chance(12) ? between(1, 2) : 0;
        int injury = chance(1) ? between(1, 5) : 0;
        int welfare = chance(3) ? between(1, 3) : 0;
        int absenteeism = penalty != null && "当月旷工".equals(penalty[5]) ? 1 : 0;
        int absence = sick + annual + injury + welfare + absenteeism;
        int rest = chance(10) ? 1 : 0;
        String points = penalty == null ? "0" : penalty[6];

        Map<String, String> data = new LinkedHashMap<>();
        data.put("工号", user.getEmployeeNo());
        data.put("姓名", user.getName());
        data.put("部门", departmentName);
        data.put("计资方式", piecework ? "计件" : "月薪");
        data.put("工作日缺勤天数", String.valueOf(absence));
        data.put("加点小时数", halves(60, 40));
        data.put("加班小时数", halves(45, 48));
        data.put("法定节假日加班小时", chance(5) ? "8" : "0");
        data.put("计资类型变化/计件时应出勤天数", piecework ? String.valueOf(workdays) : "0");
        data.put("实际出勤天数", String.valueOf(workdays - absence - rest));
        data.put("高温天数", month.getMonthValue() >= 6 && month.getMonthValue() <= 9
                ? String.valueOf(between(0, 15)) : "0");
        data.put("病假天数", String.valueOf(sick));
        data.put("工伤假天数", String.valueOf(injury));
        data.put("福利假天数合计-FL", String.valueOf(welfare));
        data.put("福利假天数备注", welfare > 0 ? pick(Arrays.asList("婚假", "陪产假", "丧假")) : "");
        data.put("入厂之前或离职之后当月工作日天数", "0");
        data.put("与加班冲抵后的缺勤天数+FL天数+DA", String.valueOf(absence));
        data.put("应出勤天数", String.valueOf(workdays));
        data.put("已调休天数", String.valueOf(rest));
        data.put("本月年休天数", String.valueOf(annual));
        data.put("当月加班调休小时数", chance(10) ? "8" : "0");
        data.put("旷工天数", String.valueOf(absenteeism));
        data.put("迟到10分钟含以内", occasional(12));
        data.put("早退10分钟含以内", occasional(5));
        data.put("迟到10-30分钟含", occasional(5));
        data.put("早退10-30分钟含", occasional(2));
        data.put("迟到30分钟以上", penalty != null && "迟到超过30分钟".equals(penalty[5]) ? "1" : "0");
        data.put("早退30分钟以上", "0");
        data.put("个人原因打卡/签到异常次数", occasional(10));
        data.put("下浮绩效点数(一级)", "0");
        data.put("减少表现奖分数(一级)", "0");
        data.put("下浮绩效点数(其他)", points);
        data.put("减少表现奖分数(其他)", "0");
        data.put("员工本人签字确认", "");
        data.put("说明", absenteeism > 0 ? "旷工记录如有异议请联系人事部门" : "");
        return data;
    }

    private void penalty(AttendanceBatch batch, YearMonth month, SysUser user, String departmentName, String[] item)
            throws IOException {
        Map<String, String> data = new LinkedHashMap<>();
        data.put("导入方式", "新增");
        data.put("编号", "");
        data.put("工号", user.getEmployeeNo());
        data.put("姓名", user.getName());
        data.put("部门", departmentName);
        // 当月的开单日期不能晚于今天
        int lastDay = month.equals(YearMonth.now()) ? LocalDate.now().getDayOfMonth() : month.lengthOfMonth();
        data.put("开单日期", month.atDay(between(1, lastDay)).toString());
        data.put("执行月份", month.toString());
        data.put("惩罚种类", item[0]);
        data.put("处罚等级", item[1]);
        data.put("处罚层级", item[2]);
        data.put("文件制度", item[3]);
        data.put("条例条款", item[4]);
        data.put("原因", item[5]);
        data.put("建议事业部", pick(Arrays.asList("第一事业部", "第二事业部", "第三事业部")));
        data.put("建议人", faker.name().lastName() + faker.name().firstName());
        data.put("无绩效奖或表现奖月数", chance(10) ? "1" : "0");
        data.put("绩效奖点数", item[6]);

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

    /** 直接写库, 避免模拟数据触发企业微信推送. */
    private void createNotices(List<SysUser> users, Long publisherId) {
        for (int i = 0; i < NOTICES.length; i++) {
            LocalDateTime createdAt = LocalDateTime.now().minusDays((NOTICES.length - i) * 18L);
            MessageNotice notice = new MessageNotice();
            notice.setTitle(NOTICES[i][0]);
            notice.setContent(NOTICES[i][1]);
            notice.setTargetType(NoticeTarget.ALL);
            notice.setPublisherId(publisherId);
            notice.setStatus(PublishStatus.PUBLISHED);
            notice.setCreatedAt(createdAt);
            noticeMapper.insert(notice);
            for (SysUser user : users) {
                message(user.getId(), MessageType.NOTICE, notice.getTitle(), notice.getContent(), notice.getId(),
                        chance(70), createdAt);
            }
            NoticeTemplate template = new NoticeTemplate();
            template.setTitle(NOTICES[i][0] + "模板");
            template.setContent(NOTICES[i][1]);
            template.setStatus(EnableStatus.ACTIVE);
            template.setCreatedAt(createdAt);
            templateMapper.insert(template);
        }
    }

    private void message(Long userId, MessageType type, String title, String content, Long bizId, boolean read,
                         LocalDateTime createdAt) {
        SysMessage message = new SysMessage();
        message.setUserId(userId);
        message.setType(type);
        message.setTitle(title);
        message.setContent(content);
        message.setBizId(bizId);
        message.setReadFlag(read);
        message.setCreatedAt(createdAt);
        messageMapper.insert(message);
    }

    /** 随手画一条曲线当作手写签名. */
    private byte[] signature() throws IOException {
        BufferedImage image = new BufferedImage(240, 80, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        graphics.setColor(Color.BLACK);
        graphics.setStroke(new BasicStroke(2f));
        int x = 20;
        int y = 40;
        for (int i = 0; i < 12; i++) {
            int nextX = x + between(8, 24);
            int nextY = between(15, 65);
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

    private boolean chance(int percent) {
        return random.nextInt(100) < percent;
    }

    private int between(int min, int max) {
        return min + random.nextInt(max - min + 1);
    }

    private String halves(int percent, int maxHalves) {
        if (!chance(percent)) {
            return "0";
        }
        int value = between(1, maxHalves);
        return value % 2 == 0 ? String.valueOf(value / 2) : value / 2 + ".5";
    }

    private String occasional(int percent) {
        return chance(percent) ? String.valueOf(between(1, 3)) : "0";
    }

    private <T> T pick(List<T> items) {
        return items.get(random.nextInt(items.size()));
    }
}
