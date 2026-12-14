package com.hrmanager.attendance.service;

import com.hrmanager.notice.entity.MessageType;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.hrmanager.attendance.entity.AttendanceBatch;
import com.hrmanager.attendance.entity.AttendancePenalty;
import com.hrmanager.attendance.entity.AttendanceRecord;
import com.hrmanager.attendance.entity.AttendanceStatus;
import com.hrmanager.attendance.mapper.AttendancePenaltyMapper;
import com.hrmanager.attendance.mapper.AttendanceRecordMapper;
import com.hrmanager.common.BusinessException;
import com.hrmanager.common.TransactionTimeouts;
import com.hrmanager.notice.service.MessageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** 考勤相关的消息: 所有文案都在这里. */
@Service
@RequiredArgsConstructor
public class AttendanceNotifier {

    private final AttendanceBatchService batchService;
    private final AttendanceRecordMapper recordMapper;
    private final AttendancePenaltyMapper penaltyMapper;
    private final MessageService messageService;

    /** 清单导入后通知员工. @param adjusted 原有考勤被改过 */
    void imported(AttendanceBatch batch, Long userId, String name, boolean adjusted) {
        messageService.send(userId, MessageType.ATTENDANCE, "考勤通知",
                name + "您好，您" + month(batch) + "的考勤" + (adjusted ? "已调整" : "已生成")
                        + "，请尽快前往员工自助-我的考勤中签收，若有疑问请联系人事部门。",
                batch.getId());
    }

    /**
     * 管理员手动提醒, 仅最新批次.
     *
     * @param type ABNORMAL 提醒有异常且未读的人, ATTENDANCE 提醒所有未确认的人
     * @return 提醒人数
     */
    @Transactional(timeout = TransactionTimeouts.BATCH_SECONDS)
    public int remind(Long batchId, String type) {
        AttendanceBatch batch = batchService.getBatch(batchId);
        if (!batchService.isLatest(batch)) {
            throw new BusinessException("仅最新批次支持提醒");
        }
        boolean abnormal = RemindType.parse(type) == RemindType.ABNORMAL;
        List<AttendanceRecord> records = abnormal ? unreadWithPenalty(batchId) : unconfirmed(batchId);
        for (AttendanceRecord record : records) {
            String content = abnormal
                    ? record.getName() + "您好，您" + month(batch) + "的考勤存在异常，请及时处理，若有疑问请联系人事部门。"
                    : record.getName() + "您好，请尽快确认您" + month(batch) + "的考勤，若有疑问请联系人事部门。";
            messageService.send(record.getUserId(), abnormal ? MessageType.ATTENDANCE_ABNORMAL : MessageType.ATTENDANCE_REMIND,
                    abnormal ? "考勤异常提醒" : "考勤提醒", content, batchId);
        }
        return records.size();
    }

    private List<AttendanceRecord> unconfirmed(Long batchId) {
        return recordMapper.selectList(recordsOf(batchId)
                .ne(AttendanceRecord::getStatus, AttendanceStatus.CONFIRMED));
    }

    private List<AttendanceRecord> unreadWithPenalty(Long batchId) {
        Set<String> employees = penaltyMapper.selectList(Wrappers.<AttendancePenalty>lambdaQuery()
                        .eq(AttendancePenalty::getBatchId, batchId))
                .stream().map(AttendancePenalty::getEmployeeNo).filter(StringUtils::hasText)
                .collect(Collectors.toSet());
        if (employees.isEmpty()) {
            return Collections.emptyList();
        }
        return recordMapper.selectList(recordsOf(batchId)
                .eq(AttendanceRecord::getStatus, AttendanceStatus.UNREAD)
                .in(AttendanceRecord::getEmployeeNo, employees));
    }

    private LambdaQueryWrapper<AttendanceRecord> recordsOf(Long batchId) {
        return Wrappers.<AttendanceRecord>lambdaQuery().eq(AttendanceRecord::getBatchId, batchId);
    }

    private String month(AttendanceBatch batch) {
        return batch.getBatchYear() + "年" + batch.getBatchMonth() + "月";
    }
}
