package com.hrmanager.notice.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.hrmanager.common.BusinessException;
import com.hrmanager.notice.dto.Recipient;
import com.hrmanager.user.entity.SysUser;
import com.hrmanager.user.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/** 指定人员发送的名单导入, 模板见需求附件 4.2. */
@Service
@RequiredArgsConstructor
public class RecipientImportService {

    private static final String HEADER = "员工工号";
    private static final int MAX_ROWS = 5000;
    private static final int MAX_LISTED = 10;

    private final SysUserMapper userMapper;

    public byte[] template() {
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Sheet1");
            sheet.createRow(0).createCell(0).setCellValue(HEADER);
            sheet.setColumnWidth(0, 18 * 256);
            workbook.write(output);
            return output.toByteArray();
        } catch (IOException ex) {
            throw new BusinessException("模板生成失败");
        }
    }

    /** 名单按工号匹配在用员工, 重复的只保留一个; 任一工号匹配不到则整批不导入. */
    public List<Recipient> parse(MultipartFile file) {
        Set<String> employeeNos = readEmployeeNos(file);
        Map<String, SysUser> users = userMapper.selectList(Wrappers.<SysUser>lambdaQuery()
                        .in(SysUser::getEmployeeNo, employeeNos)
                        .eq(SysUser::getStatus, "ACTIVE"))
                .stream()
                .collect(Collectors.toMap(SysUser::getEmployeeNo, Function.identity()));
        List<String> unmatched = employeeNos.stream()
                .filter(employeeNo -> !users.containsKey(employeeNo))
                .collect(Collectors.toList());
        if (!unmatched.isEmpty()) {
            String listed = String.join(", ", unmatched.subList(0, Math.min(MAX_LISTED, unmatched.size())));
            throw new BusinessException("共 " + unmatched.size() + " 个工号不存在或已停用: " + listed
                    + (unmatched.size() > MAX_LISTED ? " 等" : "") + "，请修改后重新导入");
        }
        List<Recipient> result = new ArrayList<>();
        for (String employeeNo : employeeNos) {
            SysUser user = users.get(employeeNo);
            result.add(new Recipient(user.getId(), user.getEmployeeNo(), user.getName()));
        }
        return result;
    }

    private Set<String> readEmployeeNos(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("请选择名单文件");
        }
        Set<String> result = new LinkedHashSet<>();
        try (Workbook workbook = WorkbookFactory.create(file.getInputStream())) {
            Sheet sheet = workbook.getSheetAt(0);
            Row header = sheet.getRow(0);
            DataFormatter formatter = new DataFormatter();
            if (header == null || !HEADER.equals(text(header.getCell(0), formatter))) {
                throw new BusinessException("未找到表头 " + HEADER + "，请使用系统模板");
            }
            if (sheet.getLastRowNum() > MAX_ROWS) {
                throw new BusinessException("单次最多导入 " + MAX_ROWS + " 人");
            }
            for (int r = 1; r <= sheet.getLastRowNum(); r++) {
                Row row = sheet.getRow(r);
                String employeeNo = row == null ? "" : text(row.getCell(0), formatter);
                if (!employeeNo.isEmpty()) {
                    result.add(employeeNo);
                }
            }
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BusinessException("名单文件读取失败，请使用系统模板");
        }
        if (result.isEmpty()) {
            throw new BusinessException("名单没有数据");
        }
        return result;
    }

    private String text(Cell cell, DataFormatter formatter) {
        return cell == null ? "" : formatter.formatCellValue(cell).trim();
    }
}
