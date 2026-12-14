package com.hrmanager.dept.service;

/** 部门模块需要知道的"部门里有没有人". 由用户模块实现, 这样部门模块不依赖用户模块. */
public interface DepartmentMembers {

    boolean hasActiveMembers(Long departmentId);
}
