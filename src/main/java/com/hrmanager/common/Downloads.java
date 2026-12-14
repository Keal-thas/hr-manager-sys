package com.hrmanager.common;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.nio.charset.StandardCharsets;

/** 文件下载响应. */
public final class Downloads {

    public static final String XLSX_VALUE = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private Downloads() {
    }

    public static ResponseEntity<byte[]> xlsx(byte[] data, String fileName) {
        return attachment(data, fileName, MediaType.parseMediaType(XLSX_VALUE));
    }

    public static ResponseEntity<byte[]> attachment(byte[] data, String fileName, MediaType type) {
        ContentDisposition disposition = ContentDisposition.builder("attachment")
                .filename(fileName, StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .contentType(type)
                .body(data);
    }
}
