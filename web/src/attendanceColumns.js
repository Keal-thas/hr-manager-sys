import { useEffect, useState } from 'react';
import api from './api';

export const columnLabel = ({ title, code, group }) => {
  if (code) return `${title}，${code}`;
  return group ? `${title}（${group}）` : title;
};

// 工号等列存在记录字段上, 其余在 data 里
const RECORD_FIELDS = { 编号: 'code', 工号: 'employeeNo', 姓名: 'name', 部门: 'departmentName' };

export const columnValue = (row, key) => (RECORD_FIELDS[key] ? row[RECORD_FIELDS[key]] : row.data?.[key]);

export function useAttendanceColumns() {
  const [columns, setColumns] = useState({ attendance: [], penalty: [] });
  useEffect(() => {
    api.get('/external/attendance/columns').then(setColumns).catch(() => {});
  }, []);
  return columns;
}

export const tableColumn = (column, width = 130) => ({
  key: column.key,
  title: columnLabel(column),
  width,
  render: (_, row) => columnValue(row, column.key)
});

// 单条考勤按列定义展开成"字段-值"行
export const fieldRows = (columns, record) => [
  { key: 'batchYear', field: '考勤年份', value: record.batchYear },
  { key: 'batchMonth', field: '考勤月份', value: record.batchMonth },
  ...columns
    .filter((column) => column.key !== '员工本人签字确认')
    .map((column) => ({ key: column.key, field: columnLabel(column), value: columnValue(record, column.key) }))
];
