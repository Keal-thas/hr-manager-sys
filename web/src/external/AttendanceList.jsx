import React, { useEffect, useState } from 'react';
import api from './api';
import { attendanceStatus } from '../shared/attendance';
import StatusTag from './StatusTag';

export default function AttendanceList({ user, onOpen }) {
  const [items, setItems] = useState(null);

  useEffect(() => {
    api.get('/external/my/attendance/history', { params: { page: 1, size: 20 } })
      .then((page) => setItems(page.records))
      .catch(() => setItems([]));
  }, []);

  return (
    <div data-testid="m-list">
      <div className="m-head">
        <div className="m-name">{user.name}</div>
        <div>{user.departmentName}</div>
      </div>
      {items === null ? <div className="m-notice">加载中…</div> : null}
      {items && items.length === 0 ? <div className="m-notice">暂无考勤数据</div> : null}
      {(items || []).map((item) => (
        <div key={item.batchId} className="m-card m-item" onClick={() => onOpen(item.batchId)}
          data-testid={`m-item-${item.batchId}`}>
          <div className="m-row">
            <b>{item.batchYear} 年 {item.batchMonth} 月</b>
            <StatusTag status={item.status} map={attendanceStatus} />
          </div>
          <div className="m-muted">
            应出勤 {item.data?.['应出勤天数'] ?? '-'} 天 · 实际出勤 {item.data?.['实际出勤天数'] ?? '-'} 天
          </div>
        </div>
      ))}
    </div>
  );
}
