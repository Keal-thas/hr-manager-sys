package com.hrmanager.auth.service;

import com.hrmanager.user.service.UserService;
import com.hrmanager.common.EnableStatus;
import com.hrmanager.common.FeatureProperties;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.hrmanager.auth.dto.CurrentUser;
import com.hrmanager.auth.dto.LoginResult;
import com.hrmanager.common.Menus;
import com.hrmanager.common.BusinessException;
import com.hrmanager.common.LogText;
import com.hrmanager.common.LoginUser;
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

    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final int LOCK_MINUTES = 15;
    private static final String LOCKED_MESSAGE = "密码错误5次，请稍后再试";

    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final RoleService roleService;
    private final UserService userService;
    private final PasswordEncoder passwordEncoder;
    private final FeatureProperties features;

    /** 失败计数和锁定要在抛出 BusinessException 后仍然提交, 所以不回滚. */
    @Transactional(noRollbackFor = BusinessException.class)
    public LoginResult login(String employeeNo, String password) {
        if (!StringUtils.hasText(employeeNo) || !StringUtils.hasText(password)) {
            throw new BusinessException("请输入工号和密码");
        }
        SysUser user = userMapper.selectOne(Wrappers.<SysUser>lambdaQuery()
                .eq(SysUser::getEmployeeNo, employeeNo.trim())
                .last("limit 1"));
        if (user == null) {
            log.warn("login failed: employeeNo={}, reason=not_found", LogText.safe(employeeNo.trim()));
            throw new BusinessException("工号不存在，请重新输入");
        }
        if (user.getStatus() != EnableStatus.ACTIVE) {
            log.warn("login failed: employeeNo={}, reason=disabled", user.getEmployeeNo());
            throw new BusinessException("账号已停用");
        }
        if (isLocked(user)) {
            log.warn("login rejected: employeeNo={}, reason=locked", user.getEmployeeNo());
            throw new BusinessException(LOCKED_MESSAGE);
        }
        if (!passwordEncoder.matches(password, user.getPassword())) {
            countFailedAttempt(user);
            log.warn("login failed: employeeNo={}, reason=bad_password, attempts={}",
                    user.getEmployeeNo(), user.getFailedAttempts());
            throw new BusinessException("密码错误，请重新输入");
        }
        user.setFailedAttempts(0);
        user.setLockedUntil(null);
        userMapper.updateById(user);
        log.info("login success: employeeNo={}", user.getEmployeeNo());
        return result(user);
    }

    /**
     * 企业微信已确认过身份 (UserID 来自企微接口), 不再校验密码.
     * 按 wecom_user_id 找人, 允许回退时再按工号找, 和推送消息的映射规则一致.
     */
    public LoginResult loginByWecomUser(String wecomUserId, boolean employeeNoFallback) {
        SysUser user = userMapper.selectOne(Wrappers.<SysUser>lambdaQuery()
                .eq(SysUser::getWecomUserId, wecomUserId).last("limit 1"));
        if (user == null && employeeNoFallback) {
            user = userMapper.selectOne(Wrappers.<SysUser>lambdaQuery()
                    .eq(SysUser::getEmployeeNo, wecomUserId).last("limit 1"));
        }
        if (user == null) {
            log.warn("wecom login failed: wecomUserId={}, reason=not_found", LogText.safe(wecomUserId));
            throw new BusinessException("企业微信账号未绑定员工，请联系管理员");
        }
        if (user.getStatus() != EnableStatus.ACTIVE) {
            throw new BusinessException("账号已停用");
        }
        log.info("wecom login success: employeeNo={}", user.getEmployeeNo());
        return result(user);
    }

    private LoginResult result(SysUser user) {
        LoginUser loginUser = loginUser(user);
        LoginResult result = new LoginResult();
        describe(result, user, loginUser.getPermissions());
        result.setLoginUser(loginUser);
        result.setRoleCode(loginUser.getRoleCode());
        return result;
    }

    /** 按会话记录的用户和版本取当前身份; 账号不存在, 已停用或版本已变 (会话作废) 时返回 null. */
    public LoginUser resume(Long userId, int sessionVersion) {
        SysUser user = userMapper.selectById(userId);
        if (user == null || user.getStatus() != EnableStatus.ACTIVE || user.getSessionVersion() != sessionVersion) {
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
        SysUser user = requireUser(loginUser.getId());
        CurrentUser result = new CurrentUser();
        describe(result, user, roleService.permissions(user.getRoleId()));
        return result;
    }

    /** 填充前端需要的当前用户信息. */
    private void describe(CurrentUser target, SysUser user, Set<String> permissions) {
        target.setUser(userService.brief(user));
        target.setPermissions(permissions);
        target.setMustChangePassword(Boolean.TRUE.equals(user.getMustChangePassword()));
        target.setAttendanceMonthSelectable(features.isAttendanceMonthSelectable());
        target.setMenus(Menus.forPermissions(permissions));
    }

    private SysUser requireUser(Long userId) {
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(401, "用户不存在");
        }
        return user;
    }

    @Transactional(noRollbackFor = BusinessException.class)
    public int changePassword(Long userId, String oldPassword, String newPassword) {
        SysUser user = requireUser(userId);
        if (isLocked(user)) {
            throw new BusinessException(LOCKED_MESSAGE);
        }
        if (!passwordEncoder.matches(oldPassword, user.getPassword())) {
            countFailedAttempt(user);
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

    private boolean isLocked(SysUser user) {
        return user.getLockedUntil() != null && user.getLockedUntil().isAfter(LocalDateTime.now());
    }

    /** 记一次密码错误; 达到上限时锁定账号并抛出锁定提示. */
    private void countFailedAttempt(SysUser user) {
        int attempts = (user.getFailedAttempts() == null ? 0 : user.getFailedAttempts()) + 1;
        boolean lock = attempts >= MAX_FAILED_ATTEMPTS;
        user.setFailedAttempts(lock ? 0 : attempts);
        if (lock) {
            user.setLockedUntil(LocalDateTime.now().plusMinutes(LOCK_MINUTES));
        }
        userMapper.updateById(user);
        if (lock) {
            log.warn("account locked: employeeNo={}, minutes={}", user.getEmployeeNo(), LOCK_MINUTES);
            throw new BusinessException(LOCKED_MESSAGE);
        }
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
}
