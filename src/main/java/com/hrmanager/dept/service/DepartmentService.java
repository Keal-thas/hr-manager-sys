package com.hrmanager.dept.service;

import com.hrmanager.dept.entity.DepartmentStatus;
import com.hrmanager.dept.dto.DepartmentSaveRequest;
import com.hrmanager.dept.dto.DepartmentNode;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.hrmanager.common.BusinessException;
import com.hrmanager.dept.entity.SysDepartment;
import com.hrmanager.dept.mapper.SysDepartmentMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DepartmentService {

    private final SysDepartmentMapper departmentMapper;
    private final DepartmentMembers members;

    public List<SysDepartment> list() {
        return departmentMapper.selectList(Wrappers.<SysDepartment>lambdaQuery()
                .eq(SysDepartment::getStatus, DepartmentStatus.ACTIVE)
                .orderByAsc(SysDepartment::getCode));
    }

    public List<DepartmentNode> tree() {
        List<SysDepartment> all = list();
        Map<Long, DepartmentNode> nodes = new LinkedHashMap<>();
        for (SysDepartment department : all) {
            DepartmentNode node = new DepartmentNode();
            node.setId(department.getId());
            node.setCode(department.getCode());
            node.setName(department.getName());
            node.setParentId(department.getParentId());
            node.setLevel(department.getLevel());
            node.setSort(department.getSort());
            nodes.put(department.getId(), node);
        }
        List<DepartmentNode> roots = new ArrayList<>();
        for (SysDepartment department : all) {
            DepartmentNode node = nodes.get(department.getId());
            if (department.getParentId() == null) {
                roots.add(node);
            } else {
                DepartmentNode parent = nodes.get(department.getParentId());
                if (parent == null) {
                    roots.add(node);
                } else {
                    parent.getChildren().add(node);
                }
            }
        }
        return roots;
    }

    public SysDepartment get(Long id) {
        SysDepartment department = departmentMapper.selectById(id);
        if (department == null || department.getStatus() == DepartmentStatus.DELETED) {
            throw new BusinessException("部门不存在");
        }
        return department;
    }

    @Transactional
    public SysDepartment create(DepartmentSaveRequest body) {
        if (!StringUtils.hasText(body.getName())) {
            throw new BusinessException("部门名称不能为空");
        }
        SysDepartment parent = null;
        int level = 1;
        if (body.getParentId() != null) {
            parent = get(body.getParentId());
            level = parent.getLevel() + 1;
            if (level > DepartmentCode.MAX_LEVEL) {
                throw new BusinessException("最多支持5级部门");
            }
        }
        validateName(body.getParentId(), body.getName(), null);
        SysDepartment department = new SysDepartment();
        department.setName(body.getName());
        department.setParentId(body.getParentId());
        department.setLevel(level);
        department.setCode(nextCode(parent, level));
        department.setStatus(DepartmentStatus.ACTIVE);
        department.setSort(body.getSort() == null ? 0 : body.getSort());
        departmentMapper.insert(department);
        return department;
    }

    @Transactional
    public SysDepartment update(Long id, DepartmentSaveRequest body) {
        SysDepartment department = get(id);
        if (StringUtils.hasText(body.getName())) {
            validateName(department.getParentId(), body.getName(), id);
            department.setName(body.getName());
        }
        if (body.getSort() != null) {
            department.setSort(body.getSort());
        }
        departmentMapper.updateById(department);
        return department;
    }

    @Transactional
    public void delete(Long id) {
        SysDepartment department = get(id);
        if (members.hasActiveMembers(id)) {
            throw new BusinessException("部门或下属部门中存在有效用户，请调整用户的归属部门后再删除");
        }
        Long childCount = departmentMapper.selectCount(Wrappers.<SysDepartment>lambdaQuery()
                .eq(SysDepartment::getParentId, id)
                .eq(SysDepartment::getStatus, DepartmentStatus.ACTIVE));
        if (childCount > 0) {
            throw new BusinessException("部门下存在子部门，请先删除子部门");
        }
        department.setStatus(DepartmentStatus.DELETED);
        departmentMapper.updateById(department);
    }

    public List<Long> descendantIds(Long departmentId) {
        List<SysDepartment> all = list();
        Map<Long, List<SysDepartment>> children = all.stream()
                .filter(d -> d.getParentId() != null)
                .collect(Collectors.groupingBy(SysDepartment::getParentId));
        List<Long> result = new ArrayList<>();
        result.add(departmentId);
        for (int i = 0; i < result.size(); i++) {
            List<SysDepartment> next = children.get(result.get(i));
            if (next != null) {
                for (SysDepartment department : next) {
                    if (!result.contains(department.getId())) {
                        result.add(department.getId());
                    }
                }
            }
        }
        return result;
    }

    public Map<Long, String> nameMap() {
        return departmentMapper.selectList(null).stream()
                .collect(Collectors.toMap(SysDepartment::getId, SysDepartment::getName, (a, b) -> a));
    }

    private void validateName(Long parentId, String name, Long excludeId) {
        LambdaQueryWrapper<SysDepartment> wrapper = Wrappers.<SysDepartment>lambdaQuery()
                .eq(SysDepartment::getStatus, DepartmentStatus.ACTIVE)
                .eq(SysDepartment::getName, name);
        if (parentId == null) {
            wrapper.isNull(SysDepartment::getParentId);
        } else {
            wrapper.eq(SysDepartment::getParentId, parentId);
        }
        if (excludeId != null) {
            wrapper.ne(SysDepartment::getId, excludeId);
        }
        if (departmentMapper.selectCount(wrapper) > 0) {
            throw new BusinessException("同级部门名称已存在");
        }
    }

    private String nextCode(SysDepartment parent, int level) {
        List<String> siblingCodes = departmentMapper.selectList(Wrappers.<SysDepartment>lambdaQuery()
                        .eq(SysDepartment::getStatus, DepartmentStatus.ACTIVE)
                        .isNull(parent == null, SysDepartment::getParentId)
                        .eq(parent != null, SysDepartment::getParentId, parent == null ? null : parent.getId()))
                .stream()
                .map(SysDepartment::getCode)
                .collect(Collectors.toList());
        return DepartmentCode.next(parent == null ? null : parent.getCode(), level, siblingCodes);
    }
}
