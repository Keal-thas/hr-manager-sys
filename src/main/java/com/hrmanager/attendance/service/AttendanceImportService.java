package com.hrmanager.attendance.service;

import com.hrmanager.common.PublishStatus;
import com.hrmanager.attendance.entity.PenaltyImportType;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.hrmanager.attendance.dto.AttendanceRow;
import com.hrmanager.attendance.dto.BatchView;
import com.hrmanager.attendance.dto.PenaltyRow;
import com.hrmanager.attendance.entity.AttendanceBatch;
import com.hrmanager.attendance.entity.AttendancePenalty;
import com.hrmanager.attendance.entity.AttendanceRecord;
import com.hrmanager.attendance.entity.AttendanceStatus;
import com.hrmanager.attendance.entity.UploadMode;
import com.hrmanager.attendance.mapper.AttendanceBatchMapper;
import com.hrmanager.attendance.mapper.AttendancePenaltyMapper;
import com.hrmanager.attendance.mapper.AttendanceRecordMapper;
import com.hrmanager.common.BusinessException;
import com.hrmanager.common.TransactionTimeouts;
import com.hrmanager.dept.service.DepartmentService;
import com.hrmanager.user.entity.SysUser;
import com.hrmanager.user.service.UserService;
import lombok.RequiredArgsConstructor;
import com.hrmanager.attendance.excel.AttendanceSheetParser;
import com.hrmanager.attendance.excel.PenaltySheetParser;
import com.hrmanager.attendance.excel.RecordDataJson;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;

/** 考勤清单和异常处罚清单的导入. 整个文件要么全部成功, 要么全部回滚. */
@Service
@RequiredArgsConstructor
public class AttendanceImportService {

    private final AttendanceBatchService batchService;
    private final AttendanceNotifier notifier;
    private final AttendanceBatchMapper batchMapper;
    private final AttendanceRecordMapper recordMapper;
    private final AttendancePenaltyMapper penaltyMapper;
    private final AttendanceSheetParser attendanceParser;
    private final PenaltySheetParser penaltyParser;
    private final RecordDataJson dataJson;
    private final UserService userService;
    private final DepartmentService departmentService;

    @Transactional(timeout = TransactionTimeouts.BATCH_SECONDS)
    public BatchView upload(int year, int monthOfYear, String modeName, MultipartFile file, Long operatorId) {
        YearMonth month = checkMonth(year, monthOfYear);
        UploadMode mode = UploadMode.parse(modeName);
        List<AttendanceRow> rows = attendanceParser.parse(file);
        Map<String, SysUser> users = matchUsers(rows);

        // 本次月份是否不早于现有最新批次, 要在写入前判断
        AttendanceBatch latest = batchService.latestBatch();
        boolean currentOrNewer = latest == null || !month.isBefore(latest.yearMonth());
        AttendanceBatch batch = prepareBatch(month, mode, currentOrNewer, operatorId);

        Map<String, AttendanceRecord> existing = mode == UploadMode.INCREMENTAL
                ? recordsByEmployeeNo(batch.getId())
                : new HashMap<>();
        Map<Long, String> deptNames = departmentService.nameMap();
        // 历史月份的增量补录不打扰员工
        boolean notify = mode != UploadMode.INCREMENTAL || currentOrNewer;
        for (AttendanceRow row : rows) {
            SysUser user = users.get(row.getEmployeeNo());
            AttendanceRecord record = existing.get(row.getEmployeeNo());
            boolean added = record == null;
            if (added) {
                record = new AttendanceRecord();
                record.setBatchId(batch.getId());
                record.setEmployeeNo(row.getEmployeeNo());
            }
            save(record, row, user, deptNames.get(user.getDepartmentId()));
            if (notify) {
                boolean adjusted = mode == UploadMode.OVERWRITE || !added;
                notifier.imported(batch, user.getId(), user.getName(), adjusted);
            }
        }
        BatchView result = batchService.view(batch);
        result.setImportedCount(rows.size());
        return result;
    }

    @Transactional(timeout = TransactionTimeouts.BATCH_SECONDS)
    public int uploadPenalties(Long batchId, MultipartFile file) {
        AttendanceBatch batch = batchService.getBatch(batchId);
        List<PenaltyRow> rows = penaltyParser.parse(file);
        Map<String, SysUser> users = userService.mapByEmployeeNo(
                rows.stream().map(PenaltyRow::getEmployeeNo).collect(Collectors.toList()));
        Set<String> inBatch = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        inBatch.addAll(recordsByEmployeeNo(batchId).keySet());
        Map<Long, String> deptNames = departmentService.nameMap();
        Map<String, Integer> nextSeqs = new HashMap<>();
        for (PenaltyRow row : rows) {
            SysUser user = users.get(row.getEmployeeNo());
            if (user == null) {
                throw new BusinessException("工号" + row.getEmployeeNo() + "不存在");
            }
            if (!row.getName().equals(user.getName())) {
                throw new BusinessException("工号" + row.getEmployeeNo() + "姓名不匹配");
            }
            if (!inBatch.contains(row.getEmployeeNo())) {
                throw new BusinessException("工号" + row.getEmployeeNo() + "不在该批次考勤中");
            }
            AttendancePenalty penalty = row.getImportType() == PenaltyImportType.MODIFY
                    ? penaltyToModify(batchId, row)
                    : newPenalty(batch, row.getEmployeeNo(), nextSeqs);
            penalty.setName(user.getName());
            penalty.setDepartmentName(deptNames.get(user.getDepartmentId()));
            penalty.setDataJson(dataJson.write(row.getData()));
            if (penalty.getId() == null) {
                penaltyMapper.insert(penalty);
            } else {
                penaltyMapper.updateById(penalty);
            }
        }
        return rows.size();
    }

    private YearMonth checkMonth(int year, int month) {
        if (year < 2000 || year > 2100) {
            throw new BusinessException("考勤年份不合法");
        }
        if (month < 1 || month > 12) {
            throw new BusinessException("考勤月份不合法");
        }
        YearMonth result = YearMonth.of(year, month);
        if (result.isAfter(YearMonth.now())) {
            throw new BusinessException("新增考勤不能晚于当前时间，请修改");
        }
        return result;
    }

    private void save(AttendanceRecord record, AttendanceRow row, SysUser user, String departmentName) {
        record.setUserId(user.getId());
        record.setName(user.getName());
        record.setDepartmentName(departmentName);
        record.setDataJson(dataJson.write(row.getData()));
        // 待业务决策: 已确认员工被覆盖/修改后是否重置, 见 docs/BUSINESS-DECISIONS.md 决策 1
        if (record.getStatus() != AttendanceStatus.CONFIRMED) {
            record.setStatus(AttendanceStatus.UNREAD);
            record.setAgree(false);
        }
        if (record.getId() == null) {
            recordMapper.insert(record);
        } else {
            recordMapper.updateById(record);
        }
    }

    /** 清单里的人必须都存在且姓名一致, 工号不能重复. */
    private Map<String, SysUser> matchUsers(List<AttendanceRow> rows) {
        Map<String, SysUser> found = userService.mapByEmployeeNo(
                rows.stream().map(AttendanceRow::getEmployeeNo).collect(Collectors.toList()));
        Map<String, SysUser> users = new LinkedHashMap<>();
        for (AttendanceRow row : rows) {
            if (users.containsKey(row.getEmployeeNo())) {
                throw new BusinessException("清单中存在重复人员，请修改后重新上传");
            }
            SysUser user = found.get(row.getEmployeeNo());
            if (user == null) {
                throw new BusinessException("工号" + row.getEmployeeNo() + "不存在，请修改后重新上传");
            }
            if (!row.getName().equals(user.getName())) {
                throw new BusinessException("工号" + row.getEmployeeNo() + "姓名不匹配，请修改后重新上传");
            }
            users.put(row.getEmployeeNo(), user);
        }
        return users;
    }

    /** 新增时建批次; 覆盖和增量沿用已有批次, 覆盖先清空明细和处罚. */
    private AttendanceBatch prepareBatch(YearMonth month, UploadMode mode, boolean currentOrNewer,
                                         Long operatorId) {
        AttendanceBatch batch = batchService.findByYearMonth(month.getYear(), month.getMonthValue());
        if (mode == UploadMode.NEW) {
            if (batch != null) {
                throw new BusinessException("该月份考勤已存在，请使用覆盖上传或增量上传");
            }
            batch = new AttendanceBatch();
            batch.setBatchYear(month.getYear());
            batch.setBatchMonth(month.getMonthValue());
            batch.setCreatedBy(operatorId);
        } else {
            if (batch == null) {
                throw new BusinessException("该月份考勤不存在，请先新增考勤");
            }
            if (mode == UploadMode.OVERWRITE) {
                if (!currentOrNewer) {
                    throw new BusinessException("仅最新批次支持覆盖上传");
                }
                recordMapper.delete(Wrappers.<AttendanceRecord>lambdaQuery()
                        .eq(AttendanceRecord::getBatchId, batch.getId()));
                penaltyMapper.delete(Wrappers.<AttendancePenalty>lambdaQuery()
                        .eq(AttendancePenalty::getBatchId, batch.getId()));
            }
        }
        batch.setUploadMode(mode);
        batch.setStatus(PublishStatus.PUBLISHED);
        batch.setPublishedAt(LocalDateTime.now());
        if (batch.getId() == null) {
            batchMapper.insert(batch);
        } else {
            batchMapper.updateById(batch);
        }
        return batch;
    }

    private Map<String, AttendanceRecord> recordsByEmployeeNo(Long batchId) {
        Map<String, AttendanceRecord> records = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (AttendanceRecord record : recordMapper.selectList(Wrappers.<AttendanceRecord>lambdaQuery()
                .eq(AttendanceRecord::getBatchId, batchId))) {
            records.put(record.getEmployeeNo(), record);
        }
        return records;
    }

    private AttendancePenalty penaltyToModify(Long batchId, PenaltyRow row) {
        AttendancePenalty penalty = penaltyMapper.selectOne(Wrappers.<AttendancePenalty>lambdaQuery()
                .eq(AttendancePenalty::getBatchId, batchId)
                .eq(AttendancePenalty::getCode, row.getCode())
                .last("limit 1"));
        if (penalty == null) {
            throw new BusinessException("编号" + row.getCode() + "未匹配到对应的处罚明细，请调整后重新导入");
        }
        if (!row.getEmployeeNo().equals(penalty.getEmployeeNo())) {
            throw new BusinessException("编号" + row.getCode() + "与工号不匹配");
        }
        return penalty;
    }

    /** 编号 = 工号 + 两位月份 + 该员工在本批次内的三位序号. */
    private AttendancePenalty newPenalty(AttendanceBatch batch, String employeeNo, Map<String, Integer> nextSeqs) {
        Integer seq = nextSeqs.get(employeeNo);
        if (seq == null) {
            seq = (int) (long) penaltyMapper.selectCount(Wrappers.<AttendancePenalty>lambdaQuery()
                    .eq(AttendancePenalty::getBatchId, batch.getId())
                    .eq(AttendancePenalty::getEmployeeNo, employeeNo)) + 1;
        }
        nextSeqs.put(employeeNo, seq + 1);
        AttendancePenalty penalty = new AttendancePenalty();
        penalty.setBatchId(batch.getId());
        penalty.setImportType(PenaltyImportType.NEW);
        penalty.setCode(employeeNo + String.format("%02d", batch.getBatchMonth()) + String.format("%03d", seq));
        penalty.setEmployeeNo(employeeNo);
        return penalty;
    }
}
