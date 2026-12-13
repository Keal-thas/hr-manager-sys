package com.hrmanager.auth.service;

import com.hrmanager.auth.dto.CurrentUser;
import com.hrmanager.auth.dto.LoginResult;
import com.hrmanager.common.Menus;
import com.hrmanager.user.dto.UserBrief;
import com.hrmanager.common.BusinessException;
import com.hrmanager.common.LogText;
import com.hrmanager.common.LoginUser;
import com.hrmanager.dept.entity.SysDepartment;
import com.hrmanager.dept.mapper.SysDepartmentMapper;
import com.hrmanager.role.entity.SysRole;
import com.hrmanager.role.mapper.SysRoleMapper;
import com.hrmanager.role.service.RoleService;
import com.hrmanager.user.entity.SysUser;
import com.hrmanager.user.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysDepartmentMapper departmentMapper;
    private final RoleService roleService;
    private final PasswordEncoder passwordEncoder;

    /** 失败计数和锁定要在抛出 BusinessException 后仍然提交, 所以不回滚. */
    @Transactional(noRollbackFor = BusinessException.class)
    public LoginResult login(String employeeNo, String password) {
        if (!StringUtils.hasText(employeeNo) || !StringUtils.hasText(password)) {
            throw new BusinessException("请输入工号和密码");
        }
        SysUser user = userMapper.selectOne(com.baomidou.mybatisplus.core.toolkit.Wrappers.<SysUser>lambdaQuery()
                .eq(SysUser::getEmployeeNo, employeeNo.trim())
                .last("limit 1"));
        if (user == null) {
            log.warn("login failed: employeeNo={}, reason=not_found", LogText.safe(employeeNo.trim()));
            throw new BusinessException("工号不存在，请重新输入");
        }
        if (!"ACTIVE".equals(user.getStatus())) {
            log.warn("login failed: employeeNo={}, reason=disabled", user.getEmployeeNo());
            throw new BusinessException("账号已停用");
        }
        LocalDateTime now = LocalDateTime.now();
        if (user.getLockedUntil() != null && user.getLockedUntil().isAfter(now)) {
            log.warn("login rejected: employeeNo={}, reason=locked", user.getEmployeeNo());
            throw new BusinessException("密码错误5次，请稍后再试");
        }
        if (!passwordEncoder.matches(password, user.getPassword())) {
            int attempts = user.getFailedAttempts() == null ? 0 : user.getFailedAttempts();
            attempts++;
            if (attempts >= 5) {
                user.setFailedAttempts(0);
                user.setLockedUntil(now.plusMinutes(15));
                userMapper.updateById(user);
                log.warn("account locked: employeeNo={}, minutes=15", user.getEmployeeNo());
                throw new BusinessException("密码错误5次，请稍后再试");
            }
            user.setFailedAttempts(attempts);
            userMapper.updateById(user);
            log.warn("login failed: employeeNo={}, reason=bad_password, attempts={}", user.getEmployeeNo(), attempts);
            throw new BusinessException("密码错误，请重新输入");
        }
        user.setFailedAttempts(0);
        user.setLockedUntil(null);
        userMapper.updateById(user);
        log.info("login success: employeeNo={}", user.getEmployeeNo());
        LoginUser loginUser = loginUser(user);
        LoginResult result = new LoginResult();
        result.setLoginUser(loginUser);
        result.setUser(view(user));
        result.setRoleCode(loginUser.getRoleCode());
        result.setPermissions(loginUser.getPermissions());
        result.setMustChangePassword(loginUser.isMustChangePassword());
        result.setMenus(Menus.forPermissions(loginUser.getPermissions()));
        return result;
    }

    /** 按会话记录的用户和版本取当前身份; 账号不存在, 已停用或版本已变 (会话作废) 时返回 null. */
    public LoginUser resume(Long userId, int sessionVersion) {
        SysUser user = userMapper.selectById(userId);
        if (user == null || !"ACTIVE".equals(user.getStatus()) || user.getSessionVersion() != sessionVersion) {
            return null;
        }
        return loginUser(user);
    }

    private LoginUser loginUser(SysUser user) {
        SysRole role = user.getRoleId() == null ? null : roleMapper.selectById(user.getRoleId());
        return new LoginUser(user.getId(), user.getEmployeeNo(), user.getName(),
                user.getDepartmentId(), role == null ? null : role.getCode(),
                roleService.permissions(role), Boolean.TRUE.equals(user.getMustChangePassword()),
                user.getSessionVersion());
    }

    public CurrentUser me(LoginUser loginUser) {
        SysUser user = userMapper.selectById(loginUser.getId());
        if (user == null) {
            throw new BusinessException(401, "用户不存在");
        }
        CurrentUser result = new CurrentUser();
        result.setUser(view(user));
        result.setPermissions(roleService.permissions(user));
        result.setMustChangePassword(Boolean.TRUE.equals(user.getMustChangePassword()));
        result.setMenus(Menus.forPermissions(roleService.permissions(user)));
        return result;
    }

    @Transactional(noRollbackFor = BusinessException.class)
    public int changePassword(Long userId, String oldPassword, String newPassword) {
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(401, "用户不存在");
        }
        LocalDateTime now = LocalDateTime.now();
        if (user.getLockedUntil() != null && user.getLockedUntil().isAfter(now)) {
            throw new BusinessException("密码错误5次，请稍后再试");
        }
        if (!passwordEncoder.matches(oldPassword, user.getPassword())) {
            int attempts = user.getFailedAttempts() == null ? 0 : user.getFailedAttempts();
            attempts++;
            if (attempts >= 5) {
                user.setFailedAttempts(0);
                user.setLockedUntil(now.plusMinutes(15));
                userMapper.updateById(user);
                throw new BusinessException("密码错误5次，请稍后再试");
            }
            user.setFailedAttempts(attempts);
            userMapper.updateById(user);
            throw new BusinessException("原密码错误，请重新录入");
        }
        validatePassword(newPassword);
        if (passwordEncoder.matches(newPassword, user.getPassword())) {
            throw new BusinessException("新密码不能与原密码相同，请重新录入");
        }
        if (user.getInitialPassword() != null && passwordEncoder.matches(newPassword, user.getInitialPassword())) {
            throw new BusinessException("新密码不能与初始密码相同，请重新录入");
        }
        user.setPassword(passwordEncoder.encode(newPassword));
        user.setMustChangePassword(false);
        user.setFailedAttempts(0);
        user.setLockedUntil(null);
        userMapper.updateById(user);
        log.info("password changed: employeeNo={}", user.getEmployeeNo());
        // 改密码后其他设备上的会话失效; 返回新版本, 让当前会话继续有效
        userMapper.revokeSessions(userId);
        return userMapper.selectById(userId).getSessionVersion();
    }

    public void validatePassword(String password) {
        if (password == null || password.length() < 8) {
            throw new BusinessException("新密码不能小于8位，请重新输入");
        }
        if (password.length() > 50) {
            throw new BusinessException("新密码不能超过50位");
        }
        if (password.matches(".*[\\u4e00-\\u9fa5].*")) {
            throw new BusinessException("密码不能包含汉字");
        }
        if (password.matches(".*\\s.*")) {
            throw new BusinessException("密码不能包含空格");
        }
        if (!password.matches(".*[A-Z].*")) {
            throw new BusinessException("新密码缺少大写字母，请重新输入");
        }
        if (!password.matches(".*[a-z].*")) {
            throw new BusinessException("新密码缺少小写字母，请重新输入");
        }
        if (!password.matches(".*\\d.*")) {
            throw new BusinessException("新密码缺少数字，请重新输入");
        }
    }

    public UserBrief view(SysUser user) {
        UserBrief item = new UserBrief();
        item.setId(user.getId());
        item.setEmployeeNo(user.getEmployeeNo());
        item.setName(user.getName());
        item.setPhone(user.getPhone());
        item.setEmail(user.getEmail());
        item.setDepartmentId(user.getDepartmentId());
        SysDepartment department = user.getDepartmentId() == null ? null : departmentMapper.selectById(user.getDepartmentId());
        item.setDepartmentName(department == null ? null : department.getName());
        item.setRoleId(user.getRoleId());
        item.setRoleName(roleService.roleName(user.getRoleId()));
        item.setStatus(user.getStatus());
        item.setMustChangePassword(user.getMustChangePassword());
        return item;
    }
}
