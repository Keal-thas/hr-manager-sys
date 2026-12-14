package com.hrmanager.notice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/** 新增和修改通知模板的请求. */
@Data
public class TemplateSaveRequest {

    @Schema(description = "标题, 最多 100 个字符")
    private String title;

    @Schema(description = "内容, 最多 10000 个字符")
    private String content;
}
