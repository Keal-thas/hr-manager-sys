package com.hrmanager.common;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
@Schema(description = "数量结果")
public class CountResult {

    @Schema(description = "数量")
    private long count;
}
