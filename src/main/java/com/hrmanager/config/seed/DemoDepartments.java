package com.hrmanager.config.seed;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.hrmanager.dept.dto.DepartmentSaveRequest;
import com.hrmanager.dept.entity.DepartmentStatus;
import com.hrmanager.dept.entity.SysDepartment;
import com.hrmanager.dept.mapper.SysDepartmentMapper;
import com.hrmanager.dept.service.DepartmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/** 演示数据里的多层部门树, 已存在则复用. */
@Component
@RequiredArgsConstructor
public class DemoDepartments {

    /** 部门路径, 路径中每级都使用同一套按名称和上级查找的逻辑, 已存在的部门直接复用. */
    private static final String[][] DEPARTMENTS = {
            {"信息科技部", "研发中心", "后端组"},
            {"信息科技部", "研发中心", "前端组"},
            {"信息科技部", "研发中心", "测试组"},
            {"信息科技部", "研发中心", "平台组", "基础架构小组", "网络小组"},
            {"信息科技部", "研发中心", "平台组", "中间件小组"},
            {"信息科技部", "运维组"},
            {"信息科技部", "数据组"},
            {"信息科技部", "安全组"},
            {"人力资源部", "人事服务组"},
            {"人力资源部", "招聘组"},
            {"人力资源部", "薪酬组"},
            {"财务部", "会计组"},
            {"财务部", "资金组"},
            {"生产制造部", "一车间", "装配组"},
            {"生产制造部", "二车间", "涂装组"},
            {"生产制造部", "设备组"},
            {"品质部", "来料检验组"},
            {"品质部", "过程检验组"},
            {"采购部", "物料采购组"},
            {"采购部", "供应商管理组"},
            {"市场部", "国内业务组"},
            {"市场部", "海外业务组"},
            {"行政部", "后勤组"},
            {"行政部", "食堂组"}
    };

    private final SysDepartmentMapper departmentMapper;
    private final DepartmentService departmentService;

    /** 按路径创建或复用部门, 返回每条路径最末级叶子部门 id. */
    List<Long> createDepartments() {
        List<Long> leaves = new ArrayList<>();
        for (String[] chain : DEPARTMENTS) {
            Long parentId = null;
            for (String name : chain) {
                parentId = department(parentId, name).getId();
            }
            leaves.add(parentId);
        }
        return leaves;
    }

    private SysDepartment department(Long parentId, String name) {
        SysDepartment existing = departmentMapper.selectOne(Wrappers.<SysDepartment>lambdaQuery()
                .eq(SysDepartment::getName, name)
                .eq(SysDepartment::getStatus, DepartmentStatus.ACTIVE)
                .isNull(parentId == null, SysDepartment::getParentId)
                .eq(parentId != null, SysDepartment::getParentId, parentId)
                .last("limit 1"));
        if (existing != null) {
            return existing;
        }
        DepartmentSaveRequest body = new DepartmentSaveRequest();
        body.setName(name);
        body.setParentId(parentId);
        return departmentService.create(body);
    }
}
