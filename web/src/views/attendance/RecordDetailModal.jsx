import React from 'react';
import { Descriptions, Modal, Table } from 'antd';
import CodeTag from '../../components/CodeTag';
import { attendanceStatus, formatTime } from '../../labels';
import { fieldRows } from '../../attendanceColumns';

// 管理员查看单条明细和签字
export default function RecordDetailModal({ columns, record, onClose }) {
  return (
    <Modal title="考勤明细详情" open onCancel={onClose} footer={null} width={760}>
      <Descriptions column={2} size="small">
        <Descriptions.Item label="工号">{record.employeeNo}</Descriptions.Item>
        <Descriptions.Item label="姓名">{record.name}</Descriptions.Item>
        <Descriptions.Item label="部门">{record.departmentName}</Descriptions.Item>
        <Descriptions.Item label="状态"><CodeTag map={attendanceStatus} value={record.status} /></Descriptions.Item>
        <Descriptions.Item label="确认时间">{formatTime(record.signatureTime)}</Descriptions.Item>
      </Descriptions>
      <Table
        style={{ marginTop: 12 }}
        size="small"
        pagination={false}
        dataSource={fieldRows(columns.attendance, record)}
        columns={[
          { title: '字段', dataIndex: 'field', width: 360 },
          { title: '值', dataIndex: 'value' }
        ]}
      />
      {record.signatureImage ? (
        <div style={{ marginTop: 12 }}>
          <div className="muted">电子签名</div>
          {record.signatureImage.startsWith('data:application/pdf') ? (
            <a href={record.signatureImage} target="_blank" rel="noreferrer">查看签字PDF</a>
          ) : (
            <img src={record.signatureImage} alt="signature" style={{ maxWidth: 420, border: '1px solid #eee' }} />
          )}
        </div>
      ) : null}
    </Modal>
  );
}
