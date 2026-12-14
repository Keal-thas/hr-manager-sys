package com.hrmanager.attendance.excel;

import com.hrmanager.attendance.dto.AttendanceRow;
import com.hrmanager.common.BusinessException;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;

/** 解析并校验上传的考勤清单. 校验规则写在 {@link AttendanceField} 里. */
@Component
public class AttendanceSheetParser {

    public List<AttendanceRow> parse(MultipartFile file) {
        List<AttendanceRow> rows = new ArrayList<>();
        for (SheetLine line : new SheetReader(AttendanceField::keyOfHeader).read(file, "考勤")) {
            validate(line);
            AttendanceRow row = new AttendanceRow();
            row.setRowNum(line.rowNum());
            row.setEmployeeNo(line.get(AttendanceField.EMPLOYEE_NO.key()));
            row.setName(line.get(AttendanceField.NAME.key()));
            row.setData(line.data());
            // 签字确认列由员工签字后赋值, 清单里的内容不导入
            row.getData().remove(AttendanceField.SIGNATURE.key());
            rows.add(row);
        }
        return rows;
    }

    private void validate(SheetLine line) {
        requireIdentity(line, AttendanceField.EMPLOYEE_NO);
        requireIdentity(line, AttendanceField.NAME);
        for (AttendanceField field : AttendanceField.values()) {
            if (field.isRequired()) {
                line.requireValue(field.key());
            }
        }
        for (AttendanceField field : AttendanceField.values()) {
            if (field.maxLength() > 0) {
                line.checkLength(field.key(), field.maxLength());
            }
            if (field.isNumber()) {
                line.checkNumber(field.key());
            }
        }
    }

    private void requireIdentity(SheetLine line, AttendanceField field) {
        if (!line.has(field.key())) {
            throw new BusinessException("第" + line.rowNum() + "行" + field.key() + "为空");
        }
    }
}
