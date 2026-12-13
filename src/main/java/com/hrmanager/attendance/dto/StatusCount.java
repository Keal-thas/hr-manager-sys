package com.hrmanager.attendance.dto;

import com.hrmanager.attendance.entity.AttendanceStatus;
import lombok.Data;

/** 某批次某状态的人数. */
@Data
public class StatusCount {

    private Long batchId;
    private AttendanceStatus status;
    private long total;
}
