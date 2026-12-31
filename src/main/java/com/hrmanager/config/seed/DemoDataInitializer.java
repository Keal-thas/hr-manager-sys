package com.hrmanager.config.seed;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.hrmanager.common.EnableStatus;
import com.hrmanager.role.entity.SysRole;
import com.hrmanager.role.mapper.SysRoleMapper;
import com.hrmanager.user.entity.SysUser;
import com.hrmanager.user.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 本地演示用的批量模拟数据, 在基础种子之后执行. 只生成一次; 固定随机种子, 结果可复现.
 */
@Slf4j
@Component
@Order(2)
@Profile({"local", "test"})
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "hrms.seed", name = "demo", havingValue = "true")
public class DemoDataInitializer implements CommandLineRunner {

    private static final String PASSWORD = "Emp123456";

    @Value("${hrms.seed.demo-employees:20000}")
    private int employees;

    @Value("${hrms.seed.demo-months:24}")
    private int months;

    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final DemoDepartments departments;
    private final DemoUsers users;
    private final DemoAttendance attendance;
    private final DemoNotices notices;

    @Override
    @Transactional
    public void run(String... args) throws Exception {
        if (userMapper.selectCount(Wrappers.<SysUser>lambdaQuery()
                .eq(SysUser::getEmployeeNo, String.valueOf(DemoUsers.FIRST_EMPLOYEE_NO))) > 0) {
            return;
        }
        SysRole employeeRole = roleMapper.selectOne(Wrappers.<SysRole>lambdaQuery()
                .eq(SysRole::getCode, "EMPLOYEE"));
        if (employeeRole == null) {
            log.warn("demo data skipped: role EMPLOYEE not found");
            return;
        }
        DemoRandom random = new DemoRandom(20260101L);
        List<Long> departmentIds = departments.createDepartments();
        users.createEmployees(employeeRole.getId(), departmentIds, employees, months, PASSWORD, random);

        List<SysUser> activeUsers = userMapper.selectList(Wrappers.<SysUser>lambdaQuery()
                .eq(SysUser::getStatus, EnableStatus.ACTIVE)
                .orderByAsc(SysUser::getEmployeeNo));
        Long publisherId = activeUsers.get(0).getId();
        attendance.createAttendance(activeUsers, publisherId, months, random);
        notices.createNotices(activeUsers, publisherId, random);
        log.info("demo data created: {} employees ({}-{}), {} months of attendance, password={}",
                employees, DemoUsers.FIRST_EMPLOYEE_NO, DemoUsers.FIRST_EMPLOYEE_NO + employees - 1,
                months, PASSWORD);
    }
}
