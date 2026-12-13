package com.hrmanager.attendance.entity;

import com.hrmanager.common.BusinessException;

/** 考勤清单上传方式. 库里存枚举名. */
public enum UploadMode {
    NEW("新增考勤"),
    OVERWRITE("覆盖上传"),
    INCREMENTAL("增量上传");

    private final String label;

    UploadMode(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /** 大小写不敏感, 不传按新增处理. */
    public static UploadMode parse(String value) {
        if (value == null) {
            return NEW;
        }
        for (UploadMode mode : values()) {
            if (mode.name().equalsIgnoreCase(value)) {
                return mode;
            }
        }
        throw new BusinessException("上传方式不合法");
    }

    /** 写导入记录说明用: 不合法的值也要能记下这次失败的导入, 按新增显示. */
    public static String labelOf(String value) {
        for (UploadMode mode : values()) {
            if (mode.name().equalsIgnoreCase(value)) {
                return mode.label;
            }
        }
        return NEW.label;
    }
}
