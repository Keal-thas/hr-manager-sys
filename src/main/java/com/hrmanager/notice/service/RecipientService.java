package com.hrmanager.notice.service;

import com.hrmanager.common.EnableStatus;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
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
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/** 指定人员发送的接收人: 按工号或姓名搜索, 或按名单导入 (模板见需求附件 4.2). */
@Service
@RequiredArgsConstructor
public class RecipientService {

    private static final String HEADER = "员工工号";
    private static final int MAX_ROWS = 5000;
    private static final int MAX_LISTED = 10;
    private static final int SEARCH_LIMIT = 20;

    private final SysUserMapper userMapper;

    /** 按工号或姓名搜索在用员工, 只返回前若干条. */
    public List<Recipient> search(String keyword) {
        LambdaQueryWrapper<SysUser> wrapper = Wrappers.<SysUser>lambdaQuery()
                .eq(SysUser::getStatus, EnableStatus.ACTIVE)
                .orderByAsc(SysUser::getEmployeeNo);
        if (StringUtils.hasText(keyword)) {
            String text = keyword.trim();
            wrapper.and(q -> q.like(SysUser::getEmployeeNo, text).or().like(SysUser::getName, text));
        }
        return userMapper.selectPage(new Page<>(1, SEARCH_LIMIT, false), wrapper)
                .getRecords()
                .stream()
                .map(this::recipient)
                .collect(Collectors.toList());
    }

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
                        .eq(SysUser::getStatus, EnableStatus.ACTIVE))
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
        return employeeNos.stream()
                .map(employeeNo -> recipient(users.get(employeeNo)))
                .collect(Collectors.toList());
    }

    private Recipient recipient(SysUser user) {
        return new Recipient(user.getId(), user.getEmployeeNo(), user.getName());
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
