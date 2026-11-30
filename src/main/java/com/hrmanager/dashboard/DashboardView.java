package com.hrmanager.dashboard;

import com.hrmanager.attendance.dto.BatchView;
import com.hrmanager.attendance.dto.RecordDetail;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "首页概览")
public class DashboardView {

    @Schema(description = "在用用户数")
    private long userCount;

    @Schema(description = "在用部门数")
    private long departmentCount;

    @Schema(description = "在用角色数")
    private long roleCount;

    @Schema(description = "通知总数")
    private long noticeCount;

    @Schema(description = "本人未读消息数")
    private long unreadCount;

    @Schema(description = "最新考勤批次, 没有时为空")
    private BatchView latestBatch;

    @Schema(description = "本人最新批次考勤, 没有时为空")
    private RecordDetail myAttendance;
}
