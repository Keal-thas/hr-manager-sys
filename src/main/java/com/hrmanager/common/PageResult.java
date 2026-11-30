package com.hrmanager.common;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "分页结果")
public class PageResult<T> {

    @Schema(description = "当前页数据")
    private List<T> records;
    @Schema(description = "总条数")
    private long total;
    @Schema(description = "当前页码")
    private long page;
    @Schema(description = "每页条数")
    private long size;
}
