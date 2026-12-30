import React, { useEffect, useState } from 'react';
import { Button, Input, Modal, Select, Space, Table } from 'antd';
import api from '../../api';
import CodeTag from '../../components/CodeTag';
import usePagedList from '../../hooks/usePagedList';
import { attendanceStatus, toOptions } from '../../labels';
import { columnLabel, tableColumn } from '../../attendanceColumns';
import OfflineSignatureModal from './OfflineSignatureModal';
import RecordDetailModal from './RecordDetailModal';

const SIGNATURE_COLUMN = '员工本人签字确认';
const REMARK_COLUMN = '说明';

export default function RecordsModal({ batch, columns, onClose }) {
  const records = usePagedList('/internal/admin/attendance/batches/records', { batchId: batch.id });
  const [departments, setDepartments] = useState([]);
  const [detail, setDetail] = useState(null);
  const [signing, setSigning] = useState(null);

  useEffect(() => {
    api.get('/internal/admin/attendance/departments', { params: { batchId: batch.id } }).then(setDepartments).catch(() => {});
  }, [batch.id]);

  const openDetail = async (id) => {
    setDetail(await api.get('/internal/admin/attendance/records/detail', { params: { id } }));
  };

  const tableColumns = [
    { title: '考勤年份', width: 90, fixed: 'left', render: () => batch.batchYear },
    { title: '考勤月份', width: 90, fixed: 'left', render: () => batch.batchMonth },
    ...columns.attendance
      .filter((column) => ![SIGNATURE_COLUMN, REMARK_COLUMN].includes(column.key))
      .map((column) => ({
        ...tableColumn(column),
        fixed: ['工号', '姓名'].includes(column.key) ? 'left' : undefined
      })),
    ...columns.attendance
      .filter((column) => column.key === SIGNATURE_COLUMN)
      .map((column) => ({
        key: column.key,
        title: columnLabel(column),
        width: 240,
        render: (_, row) => (
          <Button size="small" disabled={row.status !== 'CONFIRMED'} onClick={() => openDetail(row.id)}>
            查看签字
          </Button>
        )
      })),
    { title: '状态', dataIndex: 'status', width: 100, render: (v) => <CodeTag map={attendanceStatus} value={v} /> },
    ...columns.attendance.filter((column) => column.key === REMARK_COLUMN).map((column) => tableColumn(column, 200)),
    {
      title: '操作',
      width: 120,
      fixed: 'right',
      render: (_, row) => (
        <Space>
          <Button size="small" onClick={() => openDetail(row.id)}>详情</Button>
          {!batch.latest && row.status !== 'CONFIRMED' ? (
            <Button size="small" onClick={() => setSigning(row)}>上传签字</Button>
          ) : null}
        </Space>
      )
    }
  ];

  return (
    <Modal title={`${batch.batchYear} 年 ${batch.batchMonth} 月考勤明细`} open onCancel={onClose} footer={null} width="95vw">
      <Space style={{ marginBottom: 12 }}>
        <Select
          allowClear
          placeholder="状态"
          style={{ width: 140 }}
          onChange={(status) => records.search({ status })}
          options={toOptions(attendanceStatus)}
        />
        <Select
          allowClear
          showSearch
          placeholder="部门"
          style={{ width: 180 }}
          onChange={(departmentName) => records.search({ departmentName })}
          options={departments.map((name) => ({ value: name, label: name }))}
        />
        <Input.Search placeholder="工号 / 姓名" allowClear onSearch={(keyword) => records.search({ keyword })} />
      </Space>
      <Table rowKey="id" size="small" scroll={{ x: 'max-content' }} {...records.tableProps} columns={tableColumns} />

      {detail ? <RecordDetailModal columns={columns} record={detail} onClose={() => setDetail(null)} /> : null}
      {signing ? (
        <OfflineSignatureModal
          record={signing}
          onClose={() => setSigning(null)}
          onDone={() => { setSigning(null); records.reload(); }}
        />
      ) : null}
    </Modal>
  );
}
