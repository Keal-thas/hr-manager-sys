package com.hrmanager.dashboard;

import com.hrmanager.dept.entity.DepartmentStatus;
import com.hrmanager.common.EnableStatus;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.hrmanager.attendance.service.AttendanceBatchService;
import com.hrmanager.attendance.service.AttendanceRecordService;
import com.hrmanager.common.ApiResponse;
import com.hrmanager.common.LoginUser;
import com.hrmanager.common.SessionUtil;
import com.hrmanager.dept.entity.SysDepartment;
import com.hrmanager.dept.mapper.SysDepartmentMapper;
import com.hrmanager.notice.mapper.MessageNoticeMapper;
import com.hrmanager.notice.service.MessageService;
import com.hrmanager.role.entity.SysRole;
import com.hrmanager.role.mapper.SysRoleMapper;
import com.hrmanager.user.entity.SysUser;
import com.hrmanager.user.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;

@Tag(name = "首页", description = "首页概览")
@RestController
@RequestMapping("/api/internal/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final SysUserMapper userMapper;
    private final SysDepartmentMapper departmentMapper;
    private final SysRoleMapper roleMapper;
    private final MessageNoticeMapper noticeMapper;
    private final MessageService messageService;
    private final AttendanceBatchService batchService;
    private final AttendanceRecordService recordService;

    @Operation(summary = "首页概览数据")
    @GetMapping
    public ApiResponse<DashboardView> dashboard(HttpServletRequest request) {
        LoginUser loginUser = SessionUtil.current(request);
        DashboardView result = new DashboardView();
        result.setUserCount(userMapper.selectCount(Wrappers.<SysUser>lambdaQuery().eq(SysUser::getStatus, EnableStatus.ACTIVE)));
        result.setDepartmentCount(departmentMapper.selectCount(Wrappers.<SysDepartment>lambdaQuery()
                .eq(SysDepartment::getStatus, DepartmentStatus.ACTIVE)));
        result.setRoleCount(roleMapper.selectCount(Wrappers.<SysRole>lambdaQuery().eq(SysRole::getStatus, EnableStatus.ACTIVE)));
        result.setNoticeCount(noticeMapper.selectCount(null));
        result.setUnreadCount(messageService.unreadCount(loginUser.getId()));
        result.setLatestBatch(batchService.latestView());
        result.setMyAttendance(recordService.myCurrent(loginUser.getId(), null, null));
        return ApiResponse.ok(result);
    }
}
