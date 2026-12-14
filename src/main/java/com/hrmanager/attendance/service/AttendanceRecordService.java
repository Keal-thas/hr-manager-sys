package com.hrmanager.attendance.service;

import com.hrmanager.attendance.entity.AttendanceStatus;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hrmanager.attendance.dto.PenaltyView;
import com.hrmanager.attendance.dto.RecordDetail;
import com.hrmanager.attendance.dto.RecordSummary;
import com.hrmanager.attendance.entity.AttendanceBatch;
import com.hrmanager.attendance.entity.AttendancePenalty;
import com.hrmanager.attendance.entity.AttendanceRecord;
import com.hrmanager.attendance.mapper.AttendancePenaltyMapper;
import com.hrmanager.attendance.mapper.AttendanceRecordMapper;
import com.hrmanager.common.BusinessException;
import com.hrmanager.common.PageResult;
import lombok.RequiredArgsConstructor;
import com.hrmanager.attendance.excel.AttendanceWorkbookWriter;
import com.hrmanager.attendance.excel.RecordDataJson;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/** 考勤明细和异常处罚的查询与导出. */
@Service
@RequiredArgsConstructor
public class AttendanceRecordService {

    private final AttendanceBatchService batchService;
    private final AttendanceRecordMapper recordMapper;
    private final AttendancePenaltyMapper penaltyMapper;
    private final RecordDataJson dataJson;
    private final AttendanceWorkbookWriter workbookWriter;
    private final SignatureStorage signatureStorage;

    public AttendanceRecord getRecord(Long id) {
        AttendanceRecord record = recordMapper.selectById(id);
        if (record == null) {
            throw new BusinessException("考勤明细不存在");
        }
        return record;
    }

    /** 某员工在某批次的明细, 不在该批次时返回 null. */
    public AttendanceRecord findOwn(Long batchId, Long userId) {
        return recordMapper.selectOne(Wrappers.<AttendanceRecord>lambdaQuery()
                .eq(AttendanceRecord::getBatchId, batchId)
                .eq(AttendanceRecord::getUserId, userId)
                .last("limit 1"));
    }

    public PageResult<RecordSummary> pageRecords(Long batchId, int page, int size, String keyword, AttendanceStatus status,
                                                 String departmentName) {
        LambdaQueryWrapper<AttendanceRecord> wrapper = Wrappers.<AttendanceRecord>lambdaQuery()
                .eq(AttendanceRecord::getBatchId, batchId)
                .eq(status != null, AttendanceRecord::getStatus, status)
                .eq(StringUtils.hasText(departmentName), AttendanceRecord::getDepartmentName, departmentName)
                .orderByAsc(AttendanceRecord::getEmployeeNo);
        if (StringUtils.hasText(keyword)) {
            wrapper.and(q -> q.like(AttendanceRecord::getEmployeeNo, keyword)
                    .or().like(AttendanceRecord::getName, keyword));
        }
        Page<AttendanceRecord> result = recordMapper.selectPage(new Page<>(page, size), wrapper);
        List<RecordSummary> records = result.getRecords().stream()
                .map(record -> {
                    RecordSummary item = new RecordSummary();
                    fillSummary(item, record);
                    return item;
                })
                .collect(Collectors.toList());
        return new PageResult<>(records, result.getTotal(), result.getCurrent(), result.getSize());
    }

    public RecordDetail recordDetail(Long id) {
        AttendanceRecord record = getRecord(id);
        return detail(record, batchService.getBatch(record.getBatchId()), true);
    }

    /** 指定年月或最新批次里自己的考勤, 没有时返回 null. */
    public RecordDetail myCurrent(Long userId, Integer year, Integer month) {
        AttendanceBatch batch = year != null && month != null
                ? batchService.findByYearMonth(year, month)
                : batchService.latestBatch();
        if (batch == null) {
            return null;
        }
        AttendanceRecord record = findOwn(batch.getId(), userId);
        return record == null ? null : detail(record, batch, false);
    }

    public PageResult<RecordDetail> myHistory(Long userId, int page, int size) {
        Page<AttendanceRecord> result = recordMapper.selectHistory(new Page<>(page, size), userId);
        List<RecordDetail> records = new ArrayList<>();
        for (AttendanceRecord record : result.getRecords()) {
            records.add(detail(record, batchService.getBatch(record.getBatchId()), false));
        }
        return new PageResult<>(records, result.getTotal(), result.getCurrent(), result.getSize());
    }

    public PageResult<PenaltyView> pagePenalties(Long batchId, int page, int size, String keyword) {
        LambdaQueryWrapper<AttendancePenalty> wrapper = Wrappers.<AttendancePenalty>lambdaQuery()
                .eq(AttendancePenalty::getBatchId, batchId)
                .orderByAsc(AttendancePenalty::getCode);
        if (StringUtils.hasText(keyword)) {
            wrapper.and(q -> q.like(AttendancePenalty::getEmployeeNo, keyword)
                    .or().like(AttendancePenalty::getName, keyword)
                    .or().like(AttendancePenalty::getCode, keyword));
        }
        Page<AttendancePenalty> result = penaltyMapper.selectPage(new Page<>(page, size), wrapper);
        List<PenaltyView> records = result.getRecords().stream()
                .map(this::penaltyView)
                .collect(Collectors.toList());
        return new PageResult<>(records, result.getTotal(), result.getCurrent(), result.getSize());
    }

    public byte[] export(Long batchId) {
        batchService.getBatch(batchId);
        return workbookWriter.export(recordMapper.selectList(Wrappers.<AttendanceRecord>lambdaQuery()
                .eq(AttendanceRecord::getBatchId, batchId)
                .orderByAsc(AttendanceRecord::getEmployeeNo)));
    }

    /** @param includeSignature 是否带上签名图片 (要从对象存储读取) */
    RecordDetail detail(AttendanceRecord record, AttendanceBatch batch, boolean includeSignature) {
        RecordDetail item = new RecordDetail();
        fillSummary(item, record);
        item.setBatchYear(batch.getBatchYear());
        item.setBatchMonth(batch.getBatchMonth());
        item.setPenalties(penaltyMapper.selectList(Wrappers.<AttendancePenalty>lambdaQuery()
                        .eq(AttendancePenalty::getBatchId, record.getBatchId())
                        .eq(AttendancePenalty::getEmployeeNo, record.getEmployeeNo())
                        .orderByAsc(AttendancePenalty::getCode))
                .stream().map(this::penaltyView).collect(Collectors.toList()));
        if (includeSignature && record.getSignatureKey() != null) {
            item.setSignatureImage(signatureStorage.loadDataUrl(record.getSignatureKey()));
        }
        return item;
    }

    private void fillSummary(RecordSummary item, AttendanceRecord record) {
        item.setId(record.getId());
        item.setBatchId(record.getBatchId());
        item.setEmployeeNo(record.getEmployeeNo());
        item.setName(record.getName());
        item.setDepartmentName(record.getDepartmentName());
        item.setStatus(record.getStatus());
        item.setSignatureTime(record.getSignatureTime());
        item.setAgree(record.getAgree());
        item.setData(dataJson.read(record.getDataJson()));
    }

    private PenaltyView penaltyView(AttendancePenalty penalty) {
        PenaltyView item = new PenaltyView();
        item.setId(penalty.getId());
        item.setBatchId(penalty.getBatchId());
        item.setImportType(penalty.getImportType());
        item.setCode(penalty.getCode());
        item.setEmployeeNo(penalty.getEmployeeNo());
        item.setName(penalty.getName());
        item.setDepartmentName(penalty.getDepartmentName());
        item.setCreatedAt(penalty.getCreatedAt());
        item.setData(dataJson.read(penalty.getDataJson()));
        return item;
    }
}
