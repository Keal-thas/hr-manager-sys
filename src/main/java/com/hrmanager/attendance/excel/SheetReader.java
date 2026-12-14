package com.hrmanager.attendance.excel;

import com.hrmanager.common.BusinessException;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiFunction;

/**
 * 读上传的清单: 在前几行里找到表头, 按列名 (不按列位置) 取出每一行.
 * 读第一个工作表, 工号和姓名都空的行忽略.
 */
final class SheetReader {

    /** 表头最晚出现在第几行 (从 0 开始). */
    private static final int LAST_HEADER_ROW = 20;

    private final DataFormatter formatter = new DataFormatter();
    /** 表头文字和已占用的列键, 返回这一列的键; 不认识返回 null. */
    private final BiFunction<String, Set<String>, String> keyOfHeader;

    SheetReader(BiFunction<String, Set<String>, String> keyOfHeader) {
        this.keyOfHeader = keyOfHeader;
    }

    /** @param listName 清单名称, 用在错误提示里 */
    List<SheetLine> read(MultipartFile file, String listName) {
        try (Workbook workbook = WorkbookFactory.create(file.getInputStream())) {
            Sheet sheet = workbook.getSheetAt(0);
            Header header = findHeader(sheet);
            if (header == null) {
                throw new BusinessException("未找到" + listName + "表头，请使用系统模板");
            }
            List<SheetLine> lines = new ArrayList<>();
            for (int r = header.row + 1; r <= sheet.getLastRowNum(); r++) {
                SheetLine line = new SheetLine(r + 1, readRow(sheet.getRow(r), header.columns));
                if (line.has(AttendanceField.EMPLOYEE_NO.key()) || line.has(AttendanceField.NAME.key())) {
                    lines.add(line);
                }
            }
            if (lines.isEmpty()) {
                throw new BusinessException(listName + "清单没有数据");
            }
            return lines;
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BusinessException(listName + "清单读取失败: " + ex.getMessage());
        }
    }

    private Map<String, String> readRow(Row row, Map<String, Integer> columns) {
        Map<String, String> data = new LinkedHashMap<>();
        if (row == null) {
            return data;
        }
        columns.forEach((key, column) -> {
            String value = text(row, column);
            if (StringUtils.hasText(value)) {
                data.put(key, value);
            }
        });
        return data;
    }

    /** 认出列最多, 且包含工号和姓名的那一行是表头. */
    private Header findHeader(Sheet sheet) {
        Header best = null;
        for (int r = 0; r <= Math.min(sheet.getLastRowNum(), LAST_HEADER_ROW); r++) {
            Row row = sheet.getRow(r);
            if (row == null) {
                continue;
            }
            Map<String, Integer> columns = columnsOf(row, sheet.getRow(r + 1));
            if (columns.containsKey(AttendanceField.EMPLOYEE_NO.key())
                    && columns.containsKey(AttendanceField.NAME.key())
                    && (best == null || columns.size() > best.columns.size())) {
                best = new Header(r, columns);
            }
        }
        return best;
    }

    private Map<String, Integer> columnsOf(Row row, Row next) {
        Map<String, Integer> columns = new LinkedHashMap<>();
        for (int c = 0; c < row.getLastCellNum(); c++) {
            String header = normalize(text(row, c));
            // 需求模板里备注列与前一列共用合并的列名, 只在次行标注"备注"
            if (header.isEmpty() && next != null && normalize(text(next, c)).equals("备注")) {
                header = "备注";
            }
            if (header.isEmpty()) {
                continue;
            }
            String key = keyOfHeader.apply(header, columns.keySet());
            if (key != null) {
                columns.put(key, c);
            }
        }
        return columns;
    }

    private String text(Row row, int column) {
        Cell cell = row.getCell(column);
        return cell == null ? "" : formatter.formatCellValue(cell).trim();
    }

    private static String normalize(String header) {
        return header.replaceAll("\\s+", "")
                .replace("（", "(")
                .replace("）", ")")
                .replace("*", "");
    }

    private static final class Header {
        private final int row;
        private final Map<String, Integer> columns;

        private Header(int row, Map<String, Integer> columns) {
            this.row = row;
            this.columns = columns;
        }
    }
}
