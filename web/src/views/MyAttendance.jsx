import React, { useEffect, useRef, useState } from 'react';
import {
  Alert, Button, Card, Checkbox, Descriptions, Empty, InputNumber, Modal, Select, Space, Table, message
} from 'antd';
import api from '../api';
import CodeTag from '../components/CodeTag';
import { attendanceStatus, formatTime } from '../labels';
import { fieldRows, tableColumn, useAttendanceColumns } from '../attendanceColumns';

const now = new Date();

// 需求文档中查询结果列表展示的字段
const HISTORY_FIELDS = ['应出勤天数', '实际出勤天数', '工作日缺勤天数', '本月年休天数', '已调休天数', '病假天数', '工伤假天数'];

export default function MyAttendance() {
  const year = now.getFullYear();
  const month = now.getMonth() + 1;
  const [current, setCurrent] = useState(null);
  const [history, setHistory] = useState([]);
  const [loading, setLoading] = useState(true);
  const [open, setOpen] = useState(false);
  const [agreed, setAgreed] = useState(false);
  const [saving, setSaving] = useState(false);
  const [hasInk, setHasInk] = useState(false);
  const canvasRef = useRef(null);
  const drawing = useRef(false);
  const columns = useAttendanceColumns();
  const [detail, setDetail] = useState(null);

  const load = async (y = year, m = month) => {
    setLoading(true);
    try {
      const [cur, hist] = await Promise.all([
        api.get('/external/my/attendance/current', { params: { year: y, month: m } }),
        api.get('/external/my/attendance/history?page=1&size=10')
      ]);
      setCurrent(cur);
      setHistory(hist.records || []);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load(year, month);
  }, []);

  const dataRows = current ? fieldRows(columns.attendance, current) : [];

  // 打开明细即视为已阅读, 同步刷新两处状态
  const openHistory = async (batchId) => {
    setDetail(await api.get('/external/my/attendance/detail', { params: { batchId } }));
    await load();
  };

  const openSign = async () => {
    if (current && current.status !== 'CONFIRMED') {
      const detail = await api.get('/external/my/attendance/detail', { params: { batchId: current.batchId } });
      setCurrent(detail);
    }
    setAgreed(false);
    setHasInk(false);
    setOpen(true);
    setTimeout(() => clearCanvas(), 50);
  };

  const clearCanvas = () => {
    const canvas = canvasRef.current;
    if (!canvas) return;
    const ctx = canvas.getContext('2d');
    ctx.clearRect(0, 0, canvas.width, canvas.height);
    setHasInk(false);
  };

  const point = (event) => {
    const canvas = canvasRef.current;
    const rect = canvas.getBoundingClientRect();
    const source = event.touches ? event.touches[0] : event;
    return {
      x: (source.clientX - rect.left) * (canvas.width / rect.width),
      y: (source.clientY - rect.top) * (canvas.height / rect.height)
    };
  };

  const start = (event) => {
    event.preventDefault();
    const canvas = canvasRef.current;
    const ctx = canvas.getContext('2d');
    const { x, y } = point(event);
    drawing.current = true;
    setHasInk(true);
    ctx.strokeStyle = '#111827';
    ctx.lineWidth = 2.5;
    ctx.lineCap = 'round';
    ctx.beginPath();
    ctx.moveTo(x, y);
  };

  const move = (event) => {
    if (!drawing.current) return;
    event.preventDefault();
    const canvas = canvasRef.current;
    const ctx = canvas.getContext('2d');
    const { x, y } = point(event);
    ctx.lineTo(x, y);
    ctx.stroke();
  };

  const end = () => {
    drawing.current = false;
  };

  const submitSign = async () => {
    if (!agreed) {
      message.warning('请先勾选同意考勤内容');
      return;
    }
    if (!hasInk) {
      message.warning('请先签名');
      return;
    }
    const signatureImage = canvasRef.current.toDataURL('image/png');
    setSaving(true);
    try {
      await api.post('/external/my/attendance/confirm', { signatureImage, agree: true }, { params: { batchId: current.batchId } });
      message.success('考勤确认成功');
      setOpen(false);
      await load();
    } finally {
      setSaving(false);
    }
  };

  const penaltyRows = current?.penalties || [];

  return (
    <div data-testid="my-attendance-page">
      <Card size="small" style={{ marginBottom: 16 }}>
        <Space wrap>
          <span>考勤年份</span>
          <InputNumber value={year} disabled style={{ width: 100 }} />
          <span>考勤月份</span>
          <Select
            value={month}
            disabled
            style={{ width: 100 }}
            options={Array.from({ length: 12 }, (_, i) => ({ value: i + 1, label: `${i + 1} 月` }))}
          />
          <Button type="primary" onClick={() => load(year, month)} data-testid="attendance-query">
            查询
          </Button>
        </Space>
      </Card>
      {current ? (
        <Card
          title={`${current.batchYear} 年 ${current.batchMonth} 月考勤`}
          extra={<CodeTag map={attendanceStatus} value={current.status} />}
        >
          <Descriptions column={3} size="small" style={{ marginBottom: 16 }}>
            <Descriptions.Item label="姓名">{current.name}</Descriptions.Item>
            <Descriptions.Item label="工号">{current.employeeNo}</Descriptions.Item>
            <Descriptions.Item label="部门">{current.departmentName}</Descriptions.Item>
          </Descriptions>
          {current.status === 'CONFIRMED' ? (
            <Alert type="success" showIcon message={`已确认，签名时间 ${formatTime(current.signatureTime)}`} />
          ) : (
            <Space>
              <Button type="primary" onClick={openSign} data-testid="attendance-sign-open">阅读并签字确认</Button>
              <span className="muted">确认前请核对考勤明细</span>
            </Space>
          )}
          <Table
            style={{ marginTop: 16 }}
            size="small"
            pagination={false}
            dataSource={dataRows}
            columns={[
              { title: '字段', dataIndex: 'field', width: 360 },
              { title: '值', dataIndex: 'value' }
            ]}
          />
          {penaltyRows.length ? (
            <>
              <div className="muted" style={{ marginTop: 16, marginBottom: 8 }}>处罚明细</div>
              <Table
                rowKey="id"
                size="small"
                pagination={false}
                dataSource={penaltyRows}
                scroll={{ x: 'max-content' }}
                columns={columns.penalty.map((column) => tableColumn(column))}
              />
            </>
          ) : null}
        </Card>
      ) : (
        <Empty description="暂无可查询考勤" />
      )}

      <Card title="历史考勤" style={{ marginTop: 16 }}>
        <Table
          rowKey="id"
          size="small"
          dataSource={history}
          pagination={false}
          columns={[
            { title: '序号', width: 70, render: (_, row, index) => index + 1 },
            { title: '考勤年份', dataIndex: 'batchYear' },
            { title: '考勤月份', dataIndex: 'batchMonth' },
            ...HISTORY_FIELDS.map((key) => ({ key, title: key, render: (_, row) => row.data?.[key] })),
            { title: '状态', dataIndex: 'status', width: 100, render: (v) => <CodeTag map={attendanceStatus} value={v} /> },
            {
              title: '操作',
              width: 110,
              render: (_, row) => (
                <Button size="small" onClick={() => openHistory(row.batchId)}>考勤明细</Button>
              )
            }
          ]}
        />
      </Card>

      <Modal
        title={detail ? `${detail.batchYear} 年 ${detail.batchMonth} 月考勤明细` : '考勤明细'}
        open={!!detail}
        onCancel={() => setDetail(null)}
        footer={null}
        width={820}
      >
        {detail ? (
          <>
            <Table
              size="small"
              pagination={false}
              dataSource={fieldRows(columns.attendance, detail)}
              columns={[
                { title: '字段', dataIndex: 'field', width: 360 },
                { title: '值', dataIndex: 'value' }
              ]}
            />
            {detail.penalties?.length ? (
              <>
                <div className="muted" style={{ marginTop: 16, marginBottom: 8 }}>处罚明细</div>
                <Table
                  rowKey="id"
                  size="small"
                  pagination={false}
                  dataSource={detail.penalties}
                  scroll={{ x: 'max-content' }}
                  columns={columns.penalty.map((column) => tableColumn(column))}
                />
              </>
            ) : null}
          </>
        ) : null}
      </Modal>

      <Modal
        title="考勤签字确认"
        open={open}
        onCancel={() => setOpen(false)}
        onOk={submitSign}
        confirmLoading={saving}
        okText="提交确认"
        width={680}
        okButtonProps={{ 'data-testid': 'attendance-sign-submit' }}
      >
        <Alert
          type="info"
          showIcon
          style={{ marginBottom: 12 }}
          message="本人承诺已认真阅读本表中的内容，明白并认可其中的法律含义"
        />
        <Checkbox checked={agreed} onChange={(e) => setAgreed(e.target.checked)} data-testid="attendance-agree">
          我已阅读并同意考勤内容
        </Checkbox>
        <div style={{ marginTop: 12, marginBottom: 8 }}>请在下方签名：</div>
        <canvas
          ref={canvasRef}
          width={620}
          height={180}
          className="signature-canvas"
          data-testid="signature-canvas"
          onMouseDown={start}
          onMouseMove={move}
          onMouseUp={end}
          onMouseLeave={end}
          onTouchStart={start}
          onTouchMove={move}
          onTouchEnd={end}
        />
        <Button size="small" style={{ marginTop: 8 }} onClick={clearCanvas}>清除签名</Button>
      </Modal>
    </div>
  );
}
