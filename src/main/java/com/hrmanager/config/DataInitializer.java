package com.hrmanager.config;

import com.hrmanager.attendance.excel.AttendanceField;
import com.hrmanager.common.Menus;
import com.hrmanager.notice.entity.NoticeTarget;
import com.hrmanager.notice.entity.MessageType;
import com.hrmanager.dept.entity.DepartmentStatus;
import com.hrmanager.common.PublishStatus;
import com.hrmanager.common.EnableStatus;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hrmanager.attendance.entity.AttendanceBatch;
import com.hrmanager.attendance.entity.AttendanceRecord;
import com.hrmanager.attendance.entity.AttendanceStatus;
import com.hrmanager.attendance.entity.UploadMode;
import com.hrmanager.attendance.mapper.AttendanceBatchMapper;
import com.hrmanager.attendance.mapper.AttendanceRecordMapper;
import com.hrmanager.attendance.service.SignatureStorage;
import com.hrmanager.dept.entity.SysDepartment;
import com.hrmanager.dept.mapper.SysDepartmentMapper;
import com.hrmanager.notice.entity.MessageNotice;
import com.hrmanager.notice.entity.NoticeTemplate;
import com.hrmanager.notice.mapper.MessageNoticeMapper;
import com.hrmanager.notice.mapper.NoticeTemplateMapper;
import com.hrmanager.notice.service.MessageService;
import com.hrmanager.role.entity.SysRole;
import com.hrmanager.role.mapper.SysRoleMapper;
import com.hrmanager.user.entity.SysUser;
import com.hrmanager.user.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@Component
@Order(1)
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "hrms.seed", name = "enabled", havingValue = "true")
public class DataInitializer implements CommandLineRunner {

    private final SysRoleMapper roleMapper;
    private final SysDepartmentMapper departmentMapper;
    private final SysUserMapper userMapper;
    private final AttendanceBatchMapper batchMapper;
    private final AttendanceRecordMapper recordMapper;
    private final SignatureStorage signatureStorage;
    private final MessageNoticeMapper noticeMapper;
    private final NoticeTemplateMapper templateMapper;
    private final PasswordEncoder passwordEncoder;
    private final MessageService messageService;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional
    public void run(String... args) throws Exception {
        if (userMapper.selectCount(null) > 0) {
            return;
        }

        SysRole adminRole = role("ADMIN", "系统管理员", String.join(",", Menus.leafCodes()));
        SysRole hrRole = role("HR", "人事专员", Menus.join(
                Menus.DASHBOARD, Menus.MY_ATTENDANCE, Menus.MY_MESSAGES, Menus.PROFILE,
                Menus.ADMIN_ATTENDANCE, Menus.ADMIN_NOTICE, Menus.ADMIN_TEMPLATE,
                Menus.ADMIN_DEPT, Menus.ADMIN_USER));
        SysRole employeeRole = role("EMPLOYEE", "普通员工", Menus.join(
                Menus.DASHBOARD, Menus.MY_ATTENDANCE, Menus.MY_MESSAGES, Menus.PROFILE));

        SysDepartment it = department("0000000000", "信息科技部", null, 1);
        SysDepartment hr = department("0100000000", "人力资源部", null, 1);
        SysDepartment finance = department("0200000000", "财务部", null, 1);
        SysDepartment rd = department("0001000000", "研发中心", it.getId(), 2);
        SysDepartment hrService = department("0101000000", "人事服务组", hr.getId(), 2);

        SysUser admin = user("10001", "管理员", "Admin1234", it.getId(), adminRole.getId(),
                "13800000001", "admin@bydpcic.com");
        SysUser hrUser = user("10002", "人事专员", "Hr123456", hr.getId(), hrRole.getId(),
                "13800000002", "hr@bydpcic.com");
        SysUser zhang = user("10003", "张三", "Emp123456", rd.getId(), employeeRole.getId(),
                "13800000003", "zhang@bydpcic.com");
        SysUser li = user("10004", "李四", "Emp123456", hrService.getId(), employeeRole.getId(),
                "13800000004", "li@bydpcic.com");

        YearMonth ym = YearMonth.now();
        AttendanceBatch batch = new AttendanceBatch();
        batch.setBatchYear(ym.getYear());
        batch.setBatchMonth(ym.getMonthValue());
        batch.setStatus(PublishStatus.PUBLISHED);
        batch.setUploadMode(UploadMode.NEW);
        batch.setCreatedBy(admin.getId());
        batch.setPublishedAt(LocalDateTime.now());
        batchMapper.insert(batch);

        record(batch, admin, it.getName(), AttendanceStatus.UNREAD, false);
        record(batch, hrUser, hr.getName(), AttendanceStatus.READ, false);
        record(batch, zhang, rd.getName(), AttendanceStatus.CONFIRMED, true);
        record(batch, li, hrService.getName(), AttendanceStatus.UNREAD, false);

        for (SysUser user : Arrays.asList(admin, hrUser, zhang, li)) {
            messageService.send(user.getId(), MessageType.ATTENDANCE, "考勤通知",
                    user.getName() + "您好，您" + ym.getMonthValue() + "月份的考勤已生成，请尽快前往员工自助-我的考勤中签收。",
                    batch.getId());
        }

        MessageNotice notice = new MessageNotice();
        notice.setTitle("欢迎使用人事综合管理系统");
        notice.setContent("系统已上线，包含考勤确认、消息通知、部门与用户管理等功能。");
        notice.setTargetType(NoticeTarget.ALL);
        notice.setPublisherId(admin.getId());
        notice.setStatus(PublishStatus.PUBLISHED);
        noticeMapper.insert(notice);
        for (SysUser user : Arrays.asList(admin, hrUser, zhang, li)) {
            messageService.send(user.getId(), MessageType.NOTICE, notice.getTitle(), notice.getContent(), notice.getId());
        }

        NoticeTemplate template = new NoticeTemplate();
        template.setTitle("新员工入职通知");
        template.setContent("欢迎加入公司！请尽快完成入职资料填写并关注考勤确认。");
        template.setStatus(EnableStatus.ACTIVE);
        templateMapper.insert(template);

        log.info("seed data created: admin=10001/Admin1234, hr=10002/Hr123456, employee=10003/Emp123456");
    }

    private SysRole role(String code, String name, String permissions) {
        SysRole role = new SysRole();
        role.setCode(code);
        role.setName(name);
        role.setPermissions(permissions);
        role.setStatus(EnableStatus.ACTIVE);
        roleMapper.insert(role);
        return role;
    }

    private SysDepartment department(String code, String name, Long parentId, int level) {
        SysDepartment department = new SysDepartment();
        department.setCode(code);
        department.setName(name);
        department.setParentId(parentId);
        department.setLevel(level);
        department.setStatus(DepartmentStatus.ACTIVE);
        department.setSort(0);
        departmentMapper.insert(department);
        return department;
    }

    private SysUser user(String employeeNo, String name, String password, Long departmentId, Long roleId,
                         String phone, String email) {
        SysUser user = new SysUser();
        user.setEmployeeNo(employeeNo);
        user.setName(name);
        String encoded = passwordEncoder.encode(password);
        user.setPassword(encoded);
        user.setInitialPassword(encoded);
        user.setDepartmentId(departmentId);
        user.setRoleId(roleId);
        user.setPhone(phone);
        user.setEmail(email);
        user.setStatus(EnableStatus.ACTIVE);
        user.setMustChangePassword(false);
        user.setFailedAttempts(0);
        userMapper.insert(user);
        return user;
    }

    private void record(AttendanceBatch batch, SysUser user, String departmentName, AttendanceStatus status,
                        boolean confirmed)
            throws Exception {
        AttendanceRecord record = new AttendanceRecord();
        record.setBatchId(batch.getId());
        record.setEmployeeNo(user.getEmployeeNo());
        record.setUserId(user.getId());
        record.setName(user.getName());
        record.setDepartmentName(departmentName);
        record.setStatus(status);
        record.setDataJson(objectMapper.writeValueAsString(sampleData(user, departmentName)));
        record.setAgree(confirmed);
        if (confirmed) {
            record.setSignatureKey(signatureStorage.saveDataUrl("data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk+A8AAQUBAScY42YAAAAASUVORK5CYII="));
            record.setSignatureTime(LocalDateTime.now());
        }
        recordMapper.insert(record);
    }

    /** 一条全勤的考勤. */
    private Map<String, String> sampleData(SysUser user, String departmentName) {
        Map<String, String> data = new LinkedHashMap<>();
        for (AttendanceField field : AttendanceField.values()) {
            data.put(field.key(), "0");
        }
        data.put(AttendanceField.EMPLOYEE_NO.key(), user.getEmployeeNo());
        data.put(AttendanceField.NAME.key(), user.getName());
        data.put(AttendanceField.DEPARTMENT.key(), departmentName);
        data.put(AttendanceField.PAY_TYPE.key(), "月薪");
        data.put(AttendanceField.PIECEWORK_DUE_DAYS.key(), "22");
        data.put(AttendanceField.ACTUAL_DAYS.key(), "22");
        data.put(AttendanceField.DUE_DAYS.key(), "22");
        data.put(AttendanceField.WELFARE_REMARK.key(), "");
        data.put(AttendanceField.SIGNATURE.key(), "");
        data.put(AttendanceField.REMARK.key(), "");
        return data;
    }
}
