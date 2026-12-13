package com.hrmanager.attendance.service;

import com.hrmanager.attendance.dto.RecordDetail;
import com.hrmanager.attendance.entity.AttendanceBatch;
import com.hrmanager.attendance.entity.AttendanceRecord;
import com.hrmanager.attendance.entity.AttendanceStatus;
import com.hrmanager.attendance.mapper.AttendanceRecordMapper;
import com.hrmanager.common.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;

/** 员工阅读和签字确认, 以及管理员代传线下签字. 明细状态只在这里向后流转. */
@Service
@RequiredArgsConstructor
public class AttendanceSignService {

    private static final long MAX_SIGNATURE_BYTES = 10 * 1024 * 1024;

    private final AttendanceBatchService batchService;
    private final AttendanceRecordService recordService;
    private final AttendanceRecordMapper recordMapper;
    private final SignatureStorage signatureStorage;

    /** 员工打开自己的考勤明细, 未读变为已读. */
    @Transactional
    public RecordDetail myDetail(Long batchId, Long userId) {
        AttendanceBatch batch = batchService.getBatch(batchId);
        AttendanceRecord record = requireOwn(batchId, userId);
        if (record.getStatus() == AttendanceStatus.UNREAD) {
            record.setStatus(AttendanceStatus.READ);
            recordMapper.updateById(record);
        }
        return recordService.detail(record, batch, true);
    }

    @Transactional
    public RecordDetail confirm(Long batchId, Long userId, String signatureImage, boolean agree) {
        if (!agree) {
            throw new BusinessException("请阅读并同意考勤内容");
        }
        if (!StringUtils.hasText(signatureImage)) {
            throw new BusinessException("请完成签名");
        }
        AttendanceBatch batch = batchService.getBatch(batchId);
        AttendanceRecord record = requireOwn(batchId, userId);
        if (record.getStatus() != AttendanceStatus.CONFIRMED) {
            markConfirmed(record, signatureStorage.saveDataUrl(signatureImage));
        }
        return recordService.detail(record, batch, true);
    }

    /** 历史批次的纸质签字件由管理员上传; 最新批次必须员工在线签. */
    @Transactional
    public RecordDetail offlineSignature(Long recordId, MultipartFile file) {
        AttendanceRecord record = recordService.getRecord(recordId);
        if (record.getStatus() == AttendanceStatus.CONFIRMED) {
            throw new BusinessException("考勤已确认，无需重复上传");
        }
        if (file == null || file.isEmpty()) {
            throw new BusinessException("请选择签字文件");
        }
        if (file.getSize() > MAX_SIGNATURE_BYTES) {
            throw new BusinessException("签字文件不能超过10MB");
        }
        String contentType = file.getContentType();
        if (contentType == null || !signatureStorage.supports(contentType)) {
            throw new BusinessException("仅支持图片或PDF签字文件");
        }
        AttendanceBatch batch = batchService.getBatch(record.getBatchId());
        if (batchService.isLatest(batch)) {
            throw new BusinessException("最新批次请使用在线签字");
        }
        byte[] content;
        try {
            content = file.getBytes();
        } catch (IOException ex) {
            throw new BusinessException("签字文件读取失败");
        }
        markConfirmed(record, signatureStorage.save(content, contentType));
        return recordService.detail(record, batch, true);
    }

    private AttendanceRecord requireOwn(Long batchId, Long userId) {
        AttendanceRecord record = recordService.findOwn(batchId, userId);
        if (record == null) {
            throw new BusinessException("考勤明细不存在");
        }
        return record;
    }

    private void markConfirmed(AttendanceRecord record, String signatureKey) {
        record.setSignatureKey(signatureKey);
        record.setSignatureTime(LocalDateTime.now());
        record.setAgree(true);
        record.setStatus(AttendanceStatus.CONFIRMED);
        recordMapper.updateById(record);
    }
}
