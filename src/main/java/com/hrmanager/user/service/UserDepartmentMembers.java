package com.hrmanager.user.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.hrmanager.common.EnableStatus;
import com.hrmanager.dept.service.DepartmentMembers;
import com.hrmanager.user.entity.SysUser;
import com.hrmanager.user.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class UserDepartmentMembers implements DepartmentMembers {

    private final SysUserMapper userMapper;

    @Override
    public boolean hasActiveMembers(Long departmentId) {
        return userMapper.selectCount(Wrappers.<SysUser>lambdaQuery()
                .eq(SysUser::getDepartmentId, departmentId)
                .eq(SysUser::getStatus, EnableStatus.ACTIVE)) > 0;
    }
}
