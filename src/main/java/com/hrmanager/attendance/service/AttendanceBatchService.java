package com.hrmanager.attendance.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hrmanager.attendance.dto.BatchView;
import com.hrmanager.attendance.dto.StatusCount;
import com.hrmanager.attendance.entity.AttendanceBatch;
import com.hrmanager.attendance.entity.AttendanceRecord;
import com.hrmanager.attendance.entity.AttendanceStatus;
import com.hrmanager.attendance.mapper.AttendanceBatchMapper;
import com.hrmanager.attendance.mapper.AttendanceRecordMapper;
import com.hrmanager.common.BusinessException;
import com.hrmanager.common.PageResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** 考勤批次: 一个月一个. 年月最大的批次即"最新批次". */
@Service
@RequiredArgsConstructor
public class AttendanceBatchService {

    private final AttendanceBatchMapper batchMapper;
    private final AttendanceRecordMapper recordMapper;

    public AttendanceBatch getBatch(Long id) {
        AttendanceBatch batch = batchMapper.selectById(id);
        if (batch == null) {
            throw new BusinessException("考勤记录不存在");
        }
        return batch;
    }

    /** 没有任何批次时返回 null. */
    public AttendanceBatch latestBatch() {
        return batchMapper.selectOne(Wrappers.<AttendanceBatch>lambdaQuery()
                .orderByDesc(AttendanceBatch::getBatchYear)
                .orderByDesc(AttendanceBatch::getBatchMonth)
                .last("limit 1"));
    }

    public boolean isLatest(AttendanceBatch batch) {
        AttendanceBatch latest = latestBatch();
        return latest != null && latest.getId().equals(batch.getId());
    }

    public AttendanceBatch findByYearMonth(int year, int month) {
        return batchMapper.selectOne(Wrappers.<AttendanceBatch>lambdaQuery()
                .eq(AttendanceBatch::getBatchYear, year)
                .eq(AttendanceBatch::getBatchMonth, month));
    }

    /** 记录说明用的批次名称, 批次不存在时退回编号. */
    public String batchLabel(Long batchId) {
        AttendanceBatch batch = batchMapper.selectById(batchId);
        return batch == null ? "批次 " + batchId : batch.getBatchYear() + "年" + batch.getBatchMonth() + "月";
    }

    /** 批次内出现过的部门名称, 取导入时的快照. */
    public List<String> departmentNames(Long batchId) {
        QueryWrapper<AttendanceRecord> wrapper = new QueryWrapper<>();
        wrapper.select("DISTINCT department_name")
                .eq("batch_id", batchId)
                .isNotNull("department_name")
                .orderByAsc("department_name");
        return recordMapper.selectObjs(wrapper).stream()
                .map(String::valueOf)
                .collect(Collectors.toList());
    }

    public PageResult<BatchView> pageBatches(int page, int size, Integer year, Integer month) {
        Page<AttendanceBatch> result = batchMapper.selectPage(new Page<>(page, size),
                Wrappers.<AttendanceBatch>lambdaQuery()
                        .eq(year != null, AttendanceBatch::getBatchYear, year)
                        .eq(month != null, AttendanceBatch::getBatchMonth, month)
                        .orderByDesc(AttendanceBatch::getBatchYear)
                        .orderByDesc(AttendanceBatch::getBatchMonth));
        return new PageResult<>(views(result.getRecords()), result.getTotal(), result.getCurrent(), result.getSize());
    }

    public BatchView view(AttendanceBatch batch) {
        return views(Collections.singletonList(batch)).get(0);
    }

    /** 没有任何批次时返回 null. */
    public BatchView latestView() {
        AttendanceBatch latest = latestBatch();
        return latest == null ? null : view(latest);
    }

    private List<BatchView> views(List<AttendanceBatch> batches) {
        if (batches.isEmpty()) {
            return new ArrayList<>();
        }
        AttendanceBatch latest = latestBatch();
        Map<Long, Map<AttendanceStatus, Long>> counts = new HashMap<>();
        List<Long> ids = batches.stream().map(AttendanceBatch::getId).collect(Collectors.toList());
        for (StatusCount count : recordMapper.countByStatus(ids)) {
            counts.computeIfAbsent(count.getBatchId(), key -> new EnumMap<>(AttendanceStatus.class))
                    .put(count.getStatus(), count.getTotal());
        }
        return batches.stream()
                .map(batch -> view(batch, latest, counts.getOrDefault(batch.getId(), Collections.emptyMap())))
                .collect(Collectors.toList());
    }

    private BatchView view(AttendanceBatch batch, AttendanceBatch latest, Map<AttendanceStatus, Long> counts) {
        BatchView item = new BatchView();
        item.setId(batch.getId());
        item.setBatchYear(batch.getBatchYear());
        item.setBatchMonth(batch.getBatchMonth());
        item.setStatus(batch.getStatus());
        item.setUploadMode(batch.getUploadMode());
        item.setLatest(latest != null && latest.getId().equals(batch.getId()));
        item.setCreatedAt(batch.getCreatedAt());
        item.setPublishedAt(batch.getPublishedAt());
        item.setRecordCount(counts.values().stream().mapToLong(Long::longValue).sum());
        item.setConfirmedCount(counts.getOrDefault(AttendanceStatus.CONFIRMED, 0L));
        item.setReadCount(counts.getOrDefault(AttendanceStatus.READ, 0L));
        item.setUnreadCount(counts.getOrDefault(AttendanceStatus.UNREAD, 0L));
        return item;
    }
}
