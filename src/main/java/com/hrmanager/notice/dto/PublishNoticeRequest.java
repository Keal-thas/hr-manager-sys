package com.hrmanager.notice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "发布通知请求")
public class PublishNoticeRequest {

    @Schema(description = "标题, 最多 100 个字符", requiredMode = Schema.RequiredMode.REQUIRED)
    private String title;

    @Schema(description = "内容, 最多 10000 个字符", requiredMode = Schema.RequiredMode.REQUIRED)
    private String content;

    @Schema(description = "发送对象类型, 默认 ALL", allowableValues = {"ALL", "DEPT", "USER"})
    private String targetType;

    @Schema(description = "逗号分隔的部门 ID (DEPT, 含下级部门) 或用户 ID (USER), ALL 时忽略", example = "1,2")
    private String targetIds;

    @Schema(description = "是否同时存为模板")
    private boolean saveAsTemplate;
}
