package com.hrmanager.user.service;

import com.hrmanager.user.dto.UserDetail;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hrmanager.common.BusinessException;
import com.hrmanager.role.service.RoleService;
import com.hrmanager.common.LoginUser;
import com.hrmanager.common.PageResult;
import com.hrmanager.dept.entity.SysDepartment;
import com.hrmanager.dept.mapper.SysDepartmentMapper;
import com.hrmanager.role.entity.SysRole;
import com.hrmanager.role.mapper.SysRoleMapper;
import com.hrmanager.user.entity.SysUser;
import com.hrmanager.user.mapper.SysUserMapper;
import java.util.Collection;
import java.util.TreeMap;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UserService {

    private final SysUserMapper userMapper;
    private final SysDepartmentMapper departmentMapper;
    private final SysRoleMapper roleMapper;
    private final PasswordEncoder passwordEncoder;
    private final RoleService roleService;

    public PageResult<UserDetail> page(int page, int size, String keyword, Long departmentId, Long roleId, String status) {
        LambdaQueryWrapper<SysUser> wrapper = Wrappers.lambdaQuery();
        if (StringUtils.hasText(keyword)) {
            wrapper.and(q -> q.like(SysUser::getEmployeeNo, keyword)
                    .or().like(SysUser::getName, keyword)
                    .or().like(SysUser::getPhone, keyword));
        }
        if (departmentId != null) {
            wrapper.eq(SysUser::getDepartmentId, departmentId);
        }
        if (roleId != null) {
            wrapper.eq(SysUser::getRoleId, roleId);
        }
        if (StringUtils.hasText(status)) {
            wrapper.eq(SysUser::getStatus, status);
        }
        wrapper.orderByDesc(SysUser::getCreatedAt)
                .orderByDesc(SysUser::getId);
        Page<SysUser> result = userMapper.selectPage(new Page<>(page, size), wrapper);
        Map<Long, String> deptNames = departmentMapper.selectList(null).stream()
                .collect(Collectors.toMap(SysDepartment::getId, SysDepartment::getName, (a, b) -> a));
        Map<Long, String> roleNames = roleMapper.selectList(null).stream()
                .collect(Collectors.toMap(SysRole::getId, SysRole::getName, (a, b) -> a));
        List<UserDetail> records = result.getRecords().stream()
                .map(u -> view(u, deptNames, roleNames))
                .collect(Collectors.toList());
        return new PageResult<>(records, result.getTotal(), result.getCurrent(), result.getSize());
    }

    public SysUser get(Long id) {
        SysUser user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        return user;
    }

    public UserDetail view(Long id) {
        Map<Long, String> deptNames = departmentMapper.selectList(null).stream()
                .collect(Collectors.toMap(SysDepartment::getId, SysDepartment::getName, (a, b) -> a));
        Map<Long, String> roleNames = roleMapper.selectList(null).stream()
                .collect(Collectors.toMap(SysRole::getId, SysRole::getName, (a, b) -> a));
        return view(get(id), deptNames, roleNames);
    }

    public UserDetail view(SysUser user) {
        Map<Long, String> deptNames = departmentMapper.selectList(null).stream()
                .collect(Collectors.toMap(SysDepartment::getId, SysDepartment::getName, (a, b) -> a));
        Map<Long, String> roleNames = roleMapper.selectList(null).stream()
                .collect(Collectors.toMap(SysRole::getId, SysRole::getName, (a, b) -> a));
        return view(user, deptNames, roleNames);
    }

    private UserDetail view(SysUser user, Map<Long, String> deptNames, Map<Long, String> roleNames) {
        UserDetail item = new UserDetail();
        item.setId(user.getId());
        item.setEmployeeNo(user.getEmployeeNo());
        item.setName(user.getName());
        item.setPhone(user.getPhone());
        item.setEmail(user.getEmail());
        item.setWecomUserId(user.getWecomUserId());
        item.setDepartmentId(user.getDepartmentId());
        item.setDepartmentName(deptNames.get(user.getDepartmentId()));
        item.setRoleId(user.getRoleId());
        item.setRoleName(roleNames.get(user.getRoleId()));
        item.setStatus(user.getStatus());
        item.setMustChangePassword(user.getMustChangePassword());
        item.setCreatedAt(user.getCreatedAt());
        return item;
    }

    @Transactional
    public SysUser create(LoginUser operator, SysUser body) {
        validateEmployeeNo(body.getEmployeeNo());
        if (!StringUtils.hasText(body.getName())) {
            throw new BusinessException("姓名不能为空");
        }
        if (body.getDepartmentId() == null) {
            throw new BusinessException("请选择部门");
        }
        if (body.getRoleId() == null) {
            throw new BusinessException("请选择角色");
        }
        if (departmentMapper.selectById(body.getDepartmentId()) == null) {
            throw new BusinessException("部门不存在");
        }
        if (roleMapper.selectById(body.getRoleId()) == null) {
            throw new BusinessException("角色不存在");
        }
        requireCovers(operator, body.getRoleId());
        validatePhone(body.getPhone());
        validateEmail(body.getEmail());
        Long count = userMapper.selectCount(Wrappers.<SysUser>lambdaQuery().eq(SysUser::getEmployeeNo, body.getEmployeeNo()));
        if (count > 0) {
            throw new BusinessException("员工工号已存在，请修改后保存");
        }
        String rawPassword = StringUtils.hasText(body.getPassword()) ? body.getPassword() : "bydpcic@123";
        String encoded = passwordEncoder.encode(rawPassword);
        body.setPassword(encoded);
        body.setInitialPassword(encoded);
        body.setStatus("ACTIVE");
        body.setMustChangePassword(true);
        body.setFailedAttempts(0);
        body.setLockedUntil(null);
        userMapper.insert(body);
        return body;
    }

    @Transactional
    public SysUser update(LoginUser operator, Long id, SysUser body) {
        SysUser user = get(id);
        requireCovers(operator, user.getRoleId());
        if (StringUtils.hasText(body.getEmployeeNo()) && !body.getEmployeeNo().equals(user.getEmployeeNo())) {
            throw new BusinessException("员工工号创建后不可修改");
        }
        if (StringUtils.hasText(body.getName())) {
            user.setName(body.getName());
        }
        if (body.getDepartmentId() != null) {
            if (departmentMapper.selectById(body.getDepartmentId()) == null) {
                throw new BusinessException("部门不存在");
            }
            user.setDepartmentId(body.getDepartmentId());
        }
        if (body.getRoleId() != null) {
            if (roleMapper.selectById(body.getRoleId()) == null) {
                throw new BusinessException("角色不存在");
            }
            requireCovers(operator, body.getRoleId());
            user.setRoleId(body.getRoleId());
        }
        validatePhone(body.getPhone());
        validateEmail(body.getEmail());
        user.setPhone(body.getPhone());
        user.setEmail(body.getEmail());
        user.setWecomUserId(body.getWecomUserId());
        if (StringUtils.hasText(body.getStatus())) {
            user.setStatus(body.getStatus());
        }
        userMapper.updateById(user);
        revokeIfDisabled(user);
        return user;
    }

    @Transactional
    public void resetPassword(LoginUser operator, Long id, String newPassword) {
        SysUser user = get(id);
        requireCovers(operator, user.getRoleId());
        String raw = StringUtils.hasText(newPassword) ? newPassword : "bydpcic@123";
        String encoded = passwordEncoder.encode(raw);
        user.setPassword(encoded);
        user.setInitialPassword(encoded);
        user.setMustChangePassword(true);
        user.setFailedAttempts(0);
        user.setLockedUntil(null);
        userMapper.updateById(user);
        userMapper.revokeSessions(id);
    }

    @Transactional
    public void setStatus(LoginUser operator, Long id, String status) {
        if (!"ACTIVE".equals(status) && !"DISABLED".equals(status)) {
            throw new BusinessException("状态不合法");
        }
        SysUser user = get(id);
        requireCovers(operator, user.getRoleId());
        user.setStatus(status);
        userMapper.updateById(user);
        revokeIfDisabled(user);
    }

    /** 停用时就作废会话, 之后重新启用也要重新登录. */
    private void revokeIfDisabled(SysUser user) {
        if ("DISABLED".equals(user.getStatus())) {
            userMapper.revokeSessions(user.getId());
        }
    }

    /** 操作人可分配的角色: 启用且权限不超过自己. */
    public List<SysRole> assignableRoles(LoginUser operator) {
        return roleMapper.selectList(Wrappers.<SysRole>lambdaQuery()
                        .eq(SysRole::getStatus, "ACTIVE")
                        .orderByAsc(SysRole::getId))
                .stream()
                .filter(role -> roleService.covers(operator.getPermissions(), role.getId()))
                .collect(Collectors.toList());
    }

    /** 防止越权: 不能分配权限高于自己的角色, 也不能改动持有这类角色的账号. */
    private void requireCovers(LoginUser operator, Long roleId) {
        if (!roleService.covers(operator.getPermissions(), roleId)) {
            throw new BusinessException("无权分配或管理权限高于自己的角色");
        }
    }

    @Transactional
    public void updateProfile(Long id, String phone, String email) {
        validatePhone(phone);
        validateEmail(email);
        SysUser user = get(id);
        user.setPhone(phone);
        user.setEmail(email);
        userMapper.updateById(user);
    }

    public List<SysUser> listActive() {
        return userMapper.selectList(Wrappers.<SysUser>lambdaQuery().eq(SysUser::getStatus, "ACTIVE"));
    }

    public SysUser findByEmployeeNo(String employeeNo) {
        return userMapper.selectOne(Wrappers.<SysUser>lambdaQuery()
                .eq(SysUser::getEmployeeNo, employeeNo)
                .last("limit 1"));
    }

    /** 按工号批量查询, 工号大小写不敏感 (与库的排序规则一致); 不存在的工号不在结果里. */
    public Map<String, SysUser> mapByEmployeeNo(Collection<String> employeeNos) {
        Map<String, SysUser> users = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        if (employeeNos.isEmpty()) {
            return users;
        }
        for (SysUser user : userMapper.selectList(Wrappers.<SysUser>lambdaQuery()
                .in(SysUser::getEmployeeNo, employeeNos))) {
            users.put(user.getEmployeeNo(), user);
        }
        return users;
    }

    private void validatePhone(String phone) {
        if (StringUtils.hasText(phone) && !phone.matches("\\d{11}")) {
            throw new BusinessException("手机号必须为11位数字");
        }
    }

    private void validateEmail(String email) {
        if (StringUtils.hasText(email) && !email.matches("^[^@\\s]+@bydpcic\\.com$")) {
            throw new BusinessException("邮箱必须为@bydpcic.com");
        }
    }

    private void validateEmployeeNo(String employeeNo) {
        if (!StringUtils.hasText(employeeNo) || !employeeNo.matches("\\d+")) {
            throw new BusinessException("工号必须为数字");
        }
    }
}
