package com.hrmanager.attendance.excel;

import com.hrmanager.attendance.entity.AttendanceRecord;
import com.hrmanager.attendance.entity.AttendanceStatus;
import com.hrmanager.common.BusinessException;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

/** 生成考勤相关的 Excel: 两种导入模板和考勤导出. */
@Component
@RequiredArgsConstructor
public class AttendanceWorkbookWriter {

    private static final int COLUMN_WIDTH = 18 * 256;
    private static final int EMPLOYEE_NO_WIDTH = 12 * 256;

    private final RecordDataJson dataJson;

    public byte[] attendanceTemplate() {
        return workbook("考勤清单", "模板生成失败", this::writeAttendanceHeader);
    }

    public byte[] penaltyTemplate() {
        return workbook("考勤异常清单", "模板生成失败", sheet -> {
            Row row = sheet.createRow(0);
            CellStyle style = headerStyle(sheet.getWorkbook());
            for (PenaltyField field : PenaltyField.values()) {
                headerCell(row, field.ordinal(), field.templateHeader(), style);
                sheet.setColumnWidth(field.ordinal(), COLUMN_WIDTH);
            }
        });
    }

    /** 版式和导入模板一致, 签字确认列填是否已确认. */
    public byte[] export(List<AttendanceRecord> records) {
        return workbook("考勤清单", "导出失败", sheet -> {
            writeAttendanceHeader(sheet);
            int rowIndex = 2;
            for (AttendanceRecord record : records) {
                writeRecord(sheet.createRow(rowIndex++), record);
            }
        });
    }

    private void writeRecord(Row row, AttendanceRecord record) {
        Map<String, Object> data = dataJson.read(record.getDataJson());
        for (AttendanceField field : AttendanceField.values()) {
            String value;
            if (field == AttendanceField.SIGNATURE) {
                value = record.getStatus() == AttendanceStatus.CONFIRMED ? "已确认" : "未确认";
            } else {
                value = Objects.toString(data.get(field.key()), "");
            }
            row.createCell(field.ordinal()).setCellValue(value);
        }
    }

    private byte[] workbook(String sheetName, String failure, Consumer<Sheet> content) {
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            content.accept(workbook.createSheet(sheetName));
            workbook.write(out);
            return out.toByteArray();
        } catch (IOException | RuntimeException ex) {
            throw new BusinessException(failure);
        }
    }

    /**
     * 两行表头, 版式同需求附件: 首行列名, 次行代号或分组. 相邻的同名列名和同一分组横向合并,
     * 没有代号也没有分组的列纵向合并两行.
     */
    private void writeAttendanceHeader(Sheet sheet) {
        CellStyle style = headerStyle(sheet.getWorkbook());
        Row titles = sheet.createRow(0);
        Row subtitles = sheet.createRow(1);
        AttendanceField previous = null;
        for (AttendanceField field : AttendanceField.values()) {
            int column = field.ordinal();
            String subtitle = field.code() != null ? field.code() : field.group();
            boolean sameTitle = previous != null && field.code() != null && field.title().equals(previous.title());
            boolean sameGroup = previous != null && field.group() != null && field.group().equals(previous.group());
            headerCell(titles, column, sameTitle ? "" : field.title(), style);
            headerCell(subtitles, column, sameGroup || subtitle == null ? "" : subtitle, style);
            if (sameTitle) {
                sheet.addMergedRegion(new CellRangeAddress(0, 0, column - 1, column));
            }
            if (sameGroup) {
                sheet.addMergedRegion(new CellRangeAddress(1, 1, column - 1, column));
            }
            if (subtitle == null) {
                sheet.addMergedRegion(new CellRangeAddress(0, 1, column, column));
            }
            sheet.setColumnWidth(column, field == AttendanceField.EMPLOYEE_NO ? EMPLOYEE_NO_WIDTH : COLUMN_WIDTH);
            previous = field;
        }
    }

    private void headerCell(Row row, int index, String value, CellStyle style) {
        Cell cell = row.createCell(index);
        cell.setCellValue(value);
        cell.setCellStyle(style);
    }

    private CellStyle headerStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setBorderBottom(BorderStyle.THIN);
        style.setAlignment(HorizontalAlignment.CENTER);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        style.setWrapText(true);
        return style;
    }
}
