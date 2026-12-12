package com.hrmanager.integration.storage;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 对象存储中一个文件的元数据. */
@Data
@TableName("file_object")
public class FileObject {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String storageKey;
    /** 文件类别, 同时是键的第一段, 保留期限按类别配置. */
    private String category;
    private String contentType;
    private Long fileSize;
    private String sha256;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
    /** 为空表示不过期. */
    private LocalDateTime expiresAt;
    /** 非空表示对象已从存储删除. */
    private LocalDateTime deletedAt;
}
