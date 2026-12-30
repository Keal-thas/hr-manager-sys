import React, { useEffect, useState } from 'react';
import api from './api';
import { attendanceStatus, formatTime } from '../shared/attendance';
import { columnLabel, columnValue, useAttendanceColumns } from './attendanceColumns';
import StatusTag from './StatusTag';

// 手机上只看有内容的项
// 数值列接口可能给数字也可能给数字字符串, 0 都不展示
const hasValue = (value) => value !== null && value !== undefined && value !== '' && !(value !== true && Number(value) === 0 && String(value).trim() !== '');

// 列定义要登录后才能取, 所以在这里取而不是放在最外层
export default function AttendanceDetail({ batchId, onBack, onSign }) {
  const columns = useAttendanceColumns().attendance;
  const [record, setRecord] = useState(null);

  useEffect(() => {
    // 打开明细即视为已阅读
    api.get('/external/my/attendance/detail', { params: { batchId } }).then(setRecord);
  }, [batchId]);

  if (!record) {
    return <div className="m-notice">加载中…</div>;
  }
  const rows = columns
    .filter((column) => column.key !== '员工本人签字确认')
    .map((column) => ({ key: column.key, label: columnLabel(column), value: columnValue(record, column.key) }))
    .filter((row) => hasValue(row.value));

  return (
    <div data-testid="m-detail">
      <div className="m-bar"><span onClick={onBack} data-testid="m-back">‹ 返回</span>
        <b>{record.batchYear} 年 {record.batchMonth} 月考勤</b><span /></div>
      <div className="m-card">
        <div className="m-row"><b>{record.name}（{record.employeeNo}）</b>
          <StatusTag status={record.status} map={attendanceStatus} /></div>
        <div className="m-muted">{record.departmentName}</div>
      </div>
      <div className="m-card">
        {rows.map((row) => (
          <div key={row.key} className="m-line"><span className="m-muted">{row.label}</span><b>{row.value}</b></div>
        ))}
      </div>
      {record.status === 'CONFIRMED' ? (
        <div className="m-card">
          <div className="m-ok">已确认，签名时间 {formatTime(record.signatureTime)}</div>
          {record.signatureImage ? <img className="m-sign-img" src={record.signatureImage} alt="本人签名" /> : null}
        </div>
      ) : (
        <button className="m-btn" onClick={onSign} data-testid="m-sign-open">阅读完毕，去签字确认</button>
      )}
    </div>
  );
}
