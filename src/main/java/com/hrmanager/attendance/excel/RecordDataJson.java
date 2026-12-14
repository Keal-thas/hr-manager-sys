package com.hrmanager.attendance.excel;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hrmanager.common.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.LinkedHashMap;
import java.util.Map;

/** 考勤和处罚明细的各列数据整体以 JSON 存在一个字段里, 键见 {@link AttendanceField} 和 {@link PenaltyField}. */
@Component
@RequiredArgsConstructor
public class RecordDataJson {

    private final ObjectMapper objectMapper;

    public String write(Map<String, String> data) {
        try {
            return objectMapper.writeValueAsString(data);
        } catch (JsonProcessingException ex) {
            throw new BusinessException("数据序列化失败");
        }
    }

    /** 空值或损坏的内容按没有数据处理. */
    public Map<String, Object> read(String json) {
        if (!StringUtils.hasText(json)) {
            return new LinkedHashMap<>();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {
            });
        } catch (JsonProcessingException ex) {
            return new LinkedHashMap<>();
        }
    }
}
