package com.hrmanager.notice.entity;

import com.hrmanager.common.EnableStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("notice_template")
@Schema(description = "通知模板")
public class NoticeTemplate {

    @Schema(description = "模板 ID", accessMode = Schema.AccessMode.READ_ONLY)
    @TableId(type = IdType.AUTO)
    private Long id;
    @Schema(description = "标题, 最多 200 个字符")
    private String title;
    @Schema(description = "内容, 最多 10000 个字符")
    private String content;
    @Schema(description = "状态", accessMode = Schema.AccessMode.READ_ONLY)
    private EnableStatus status;
    @Schema(description = "创建时间", accessMode = Schema.AccessMode.READ_ONLY)
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
