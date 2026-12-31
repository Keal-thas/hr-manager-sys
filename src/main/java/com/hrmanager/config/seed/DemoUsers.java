package com.hrmanager.config.seed;

import com.hrmanager.common.EnableStatus;
import com.hrmanager.user.entity.SysUser;
import com.hrmanager.user.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/** 批量生成演示员工. */
@Component
@RequiredArgsConstructor
public class DemoUsers {

    static final int FIRST_EMPLOYEE_NO = 20001;

    private final SysUserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    void createEmployees(Long roleId, List<Long> departmentIds, int employees, int months,
                         String rawPassword, DemoRandom random) {
        // BCrypt 较慢, 演示账号共用一次加密结果
        String password = passwordEncoder.encode(rawPassword);
        for (int i = 0; i < employees; i++) {
            String employeeNo = String.valueOf(FIRST_EMPLOYEE_NO + i);
            SysUser user = new SysUser();
            user.setEmployeeNo(employeeNo);
            user.setName(random.personName());
            user.setPassword(password);
            user.setInitialPassword(password);
            user.setDepartmentId(random.pick(departmentIds));
            user.setRoleId(roleId);
            user.setPhone(random.mobilePhone());
            user.setEmail(employeeNo + "@example.com");
            user.setStatus(random.chance(3) ? EnableStatus.DISABLED : EnableStatus.ACTIVE);
            user.setMustChangePassword(random.chance(1));
            user.setFailedAttempts(0);
            LocalDateTime createdAt = LocalDateTime.now().minusDays(random.between(months * 31, 1500));
            user.setCreatedAt(createdAt);
            user.setUpdatedAt(createdAt);
            userMapper.insert(user);
        }
    }
}
