package com.hrmanager.attendance.excel;

import com.hrmanager.common.BusinessException;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.Map;

/** 上传文件里的一行数据, 以及两种清单共用的单元格校验. */
final class SheetLine {

    private static final int MAX_DECIMALS = 6;

    private final int rowNum;
    private final Map<String, String> data;

    SheetLine(int rowNum, Map<String, String> data) {
        this.rowNum = rowNum;
        this.data = data;
    }

    /** Excel 里的行号, 从 1 开始. */
    int rowNum() {
        return rowNum;
    }

    /** 列键到单元格文字, 空单元格不在里面. */
    Map<String, String> data() {
        return data;
    }

    String get(String key) {
        return data.get(key);
    }

    boolean has(String key) {
        return StringUtils.hasText(data.get(key));
    }

    void requireValue(String key) {
        if (!has(key)) {
            throw mustFix(key + "为空");
        }
    }

    void checkLength(String key, int max) {
        if (has(key) && data.get(key).length() > max) {
            throw mustFix(key + "最多支持" + max + "个字符");
        }
    }

    /** 有值时必须是数字, 最多 6 位小数. */
    void checkNumber(String key) {
        if (!has(key)) {
            return;
        }
        BigDecimal value;
        try {
            value = new BigDecimal(data.get(key).replace(",", ""));
        } catch (NumberFormatException ex) {
            throw mustFix(key + "格式错误");
        }
        if (value.stripTrailingZeros().scale() > MAX_DECIMALS) {
            throw mustFix(key + "最多支持小数点后" + MAX_DECIMALS + "位");
        }
    }

    /** 带上工号的错误提示. */
    BusinessException error(String problem) {
        return new BusinessException("工号" + data.get(AttendanceField.EMPLOYEE_NO.key()) + "，" + problem);
    }

    /** 同上, 并提示改文件后重传. */
    BusinessException mustFix(String problem) {
        return error(problem + "，请修改后重新上传");
    }
}
