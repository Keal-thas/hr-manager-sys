package com.hrmanager.notice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
@Schema(description = "通知接收人")
public class Recipient {

    @Schema(description = "用户 ID")
    private Long id;

    @Schema(description = "工号")
    private String employeeNo;

    @Schema(description = "姓名")
    private String name;
}
