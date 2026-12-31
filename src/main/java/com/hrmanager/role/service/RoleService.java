package com.hrmanager.role.service;

import com.hrmanager.role.dto.RoleSaveRequest;
import com.hrmanager.common.LoginUser;
import com.hrmanager.common.Menus;
import com.hrmanager.common.EnableStatus;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.hrmanager.common.BusinessException;
import com.hrmanager.role.entity.SysRole;
import com.hrmanager.role.mapper.SysRoleMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RoleService {

    private final SysRoleMapper roleMapper;

    public List<SysRole> list() {
        return roleMapper.selectList(Wrappers.<SysRole>lambdaQuery().orderByAsc(SysRole::getId));
    }

    public SysRole get(Long id) {
        SysRole role = roleMapper.selectById(id);
        if (role == null) {
            throw new BusinessException("角色不存在");
        }
        return role;
    }

    @Transactional
    public SysRole create(LoginUser operator, RoleSaveRequest body) {
        if (!StringUtils.hasText(body.getCode()) || !StringUtils.hasText(body.getName())) {
            throw new BusinessException("角色编码和名称不能为空");
        }
        Long count = roleMapper.selectCount(Wrappers.<SysRole>lambdaQuery().eq(SysRole::getCode, body.getCode()));
        if (count > 0) {
            throw new BusinessException("角色编码已存在");
        }
        SysRole role = new SysRole();
        role.setCode(body.getCode());
        role.setName(body.getName());
        String permissions = body.getPermissions() == null ? "" : body.getPermissions();
        Set<String> requested = parse(permissions);
        requireValidPermissions(requested);
        requireCovers(operator, requested);
        role.setPermissions(permissions);
        role.setStatus(EnableStatus.ACTIVE);
        roleMapper.insert(role);
        return role;
    }

    @Transactional
    public SysRole update(LoginUser operator, Long id, RoleSaveRequest body) {
        SysRole role = get(id);
        requireCovers(operator, parse(role.getPermissions()));
        if (StringUtils.hasText(body.getName())) {
            role.setName(body.getName());
        }
        if (body.getPermissions() != null) {
            Set<String> requested = parse(body.getPermissions());
            requireValidPermissions(requested);
            requireCovers(operator, requested);
            role.setPermissions(body.getPermissions());
        }
        if (body.getStatus() != null) {
            role.setStatus(body.getStatus());
        }
        roleMapper.updateById(role);
        return role;
    }

    @Transactional
    public void disable(LoginUser operator, Long id) {
        SysRole role = get(id);
        requireCovers(operator, parse(role.getPermissions()));
        role.setStatus(EnableStatus.DISABLED);
        roleMapper.updateById(role);
    }

    public Set<String> permissions(Long roleId) {
        return permissions(roleId == null ? null : roleMapper.selectById(roleId));
    }

    /** 没有角色或角色已停用时没有任何权限. */
    public Set<String> permissions(SysRole role) {
        if (role == null || role.getStatus() != EnableStatus.ACTIVE) {
            return Collections.emptySet();
        }
        return parse(role.getPermissions());
    }

    /** 持有 granted 权限的人能否管理该角色: 角色的权限 (不论是否启用) 不超出 granted. */
    public boolean covers(Set<String> granted, Long roleId) {
        if (roleId == null) {
            return true;
        }
        SysRole role = roleMapper.selectById(roleId);
        return role == null || covers(granted, parse(role.getPermissions()));
    }

    public String roleName(Long roleId) {
        if (roleId == null) {
            return null;
        }
        SysRole role = roleMapper.selectById(roleId);
        return role == null ? null : role.getName();
    }

    private static boolean covers(Set<String> granted, Set<String> permissions) {
        return granted.contains("*") || granted.containsAll(permissions);
    }

    /** 防止越权: 不能改动权限高于自己的角色, 也不能给角色加上自己没有的权限. */
    private static void requireCovers(LoginUser operator, Set<String> permissions) {
        if (!covers(operator.getPermissions(), permissions)) {
            throw new BusinessException("无权分配或管理权限高于自己的角色");
        }
    }

    /** 角色权限只能是叶子菜单编码; 分组编码和未知编码会拒绝. */
    private static void requireValidPermissions(Set<String> permissions) {
        for (String code : permissions) {
            if (!"*".equals(code) && !Menus.isLeafCode(code)) {
                throw new BusinessException("无效的菜单权限: " + code);
            }
        }
    }

    private static Set<String> parse(String permissions) {
        if (!StringUtils.hasText(permissions)) {
            return Collections.emptySet();
        }
        return Arrays.stream(permissions.split(","))
                .map(String::trim)
                .filter(StringUtils::hasText)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }
}
