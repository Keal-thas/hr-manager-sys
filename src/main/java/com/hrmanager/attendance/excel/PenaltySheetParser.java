package com.hrmanager.attendance.excel;

import com.hrmanager.attendance.dto.PenaltyRow;
import com.hrmanager.attendance.entity.PenaltyImportType;
import com.hrmanager.common.BusinessException;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

import static com.hrmanager.attendance.excel.PenaltyField.BONUS_POINTS;
import static com.hrmanager.attendance.excel.PenaltyField.CODE;
import static com.hrmanager.attendance.excel.PenaltyField.EMPLOYEE_NO;
import static com.hrmanager.attendance.excel.PenaltyField.EXECUTION_MONTH;
import static com.hrmanager.attendance.excel.PenaltyField.IMPORT_TYPE;
import static com.hrmanager.attendance.excel.PenaltyField.ISSUE_DATE;
import static com.hrmanager.attendance.excel.PenaltyField.NAME;
import static com.hrmanager.attendance.excel.PenaltyField.NO_BONUS_MONTHS;

/** 解析并校验上传的异常处罚清单. */
@Component
public class PenaltySheetParser {

    public List<PenaltyRow> parse(MultipartFile file) {
        List<PenaltyRow> rows = new ArrayList<>();
        for (SheetLine line : new SheetReader(PenaltyField::keyOfHeader).read(file, "考勤异常")) {
            if (!line.has(EMPLOYEE_NO.key()) || !line.has(NAME.key())) {
                throw new BusinessException("第" + line.rowNum() + "行工号或姓名为空");
            }
            line.requireValue(IMPORT_TYPE.key());
            boolean modify = isModify(line.get(IMPORT_TYPE.key()));
            validate(line, modify);

            PenaltyRow row = new PenaltyRow();
            row.setRowNum(line.rowNum());
            row.setImportType(modify ? PenaltyImportType.MODIFY : PenaltyImportType.NEW);
            row.setCode(line.get(CODE.key()));
            row.setEmployeeNo(line.get(EMPLOYEE_NO.key()));
            row.setName(line.get(NAME.key()));
            row.setData(line.data());
            rows.add(row);
        }
        return rows;
    }

    private void validate(SheetLine line, boolean modify) {
        if (modify && !line.has(CODE.key())) {
            throw line.error("导入方式为修改时编号不能为空");
        }
        if (!modify && line.has(CODE.key())) {
            throw line.error("导入方式为新增时编号必须为空");
        }
        checkDate(line);
        checkMonth(line);
        for (PenaltyField field : PenaltyField.values()) {
            if (field.isRequired()) {
                line.requireValue(field.key());
            }
            if (field.maxLength() > 0) {
                line.checkLength(field.key(), field.maxLength());
            }
        }
        line.checkNumber(NO_BONUS_MONTHS.key());
        line.checkNumber(BONUS_POINTS.key());
    }

    private void checkDate(SheetLine line) {
        if (!line.has(ISSUE_DATE.key())) {
            return;
        }
        try {
            LocalDate.parse(line.get(ISSUE_DATE.key()));
        } catch (DateTimeParseException ex) {
            throw line.mustFix(ISSUE_DATE.key() + "格式应为yyyy-MM-dd");
        }
    }

    private void checkMonth(SheetLine line) {
        if (!line.has(EXECUTION_MONTH.key())) {
            return;
        }
        try {
            YearMonth.parse(line.get(EXECUTION_MONTH.key()));
        } catch (DateTimeParseException ex) {
            throw line.mustFix(EXECUTION_MONTH.key() + "格式应为YYYY-MM");
        }
    }

    /** "导入方式"列中文和枚举名都接受, 其他值按新增. */
    private static boolean isModify(String importType) {
        return "修改".equals(importType) || PenaltyImportType.MODIFY.name().equalsIgnoreCase(importType);
    }
}
