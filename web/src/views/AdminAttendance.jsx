import React, { useState } from 'react';
import { Button, Card, Form, InputNumber, Select, Space, Table, Tag, Upload, message } from 'antd';
import { DownloadOutlined, UploadOutlined } from '@ant-design/icons';
import api, { BATCH_TIMEOUT, openDownload } from '../api';
import usePagedList from '../hooks/usePagedList';
import { monthOptions } from '../labels';
import { useAttendanceColumns } from '../attendanceColumns';
import PenaltiesModal from './attendance/PenaltiesModal';
import RecordsModal from './attendance/RecordsModal';

const today = new Date();
const defaultYear = today.getMonth() === 0 ? today.getFullYear() - 1 : today.getFullYear();
const defaultMonth = today.getMonth() === 0 ? 12 : today.getMonth();

export default function AdminAttendance() {
  const columns = useAttendanceColumns();
  const batches = usePagedList('/internal/admin/attendance/batches');
  const [filters, setFilters] = useState({});
  const [fileList, setFileList] = useState([]);
  const [uploading, setUploading] = useState(false);
  const [recordBatch, setRecordBatch] = useState(null);
  const [penaltyBatch, setPenaltyBatch] = useState(null);

  const submitUpload = async (values) => {
    if (!fileList.length) {
      message.warning('请选择考勤 Excel 文件');
      return;
    }
    const formData = new FormData();
    formData.append('year', values.year);
    formData.append('month', values.month);
    formData.append('mode', values.mode);
    formData.append('file', fileList[0].originFileObj);
    setUploading(true);
    try {
      await api.post('/internal/admin/attendance/upload', formData, { timeout: BATCH_TIMEOUT });
      message.success('上传成功');
      setFileList([]);
      batches.search({});
    } finally {
      setUploading(false);
    }
  };

  const remind = async (batch, type) => {
    const result = await api.post('/internal/admin/attendance/batches/remind', null, { params: { id: batch.id, type }, timeout: BATCH_TIMEOUT });
    message.success(`已发送 ${result.count} 条提醒`);
  };

  const resetFilters = () => {
    setFilters({});
    batches.search({ year: undefined, month: undefined });
  };

  return (
    <div data-testid="admin-attendance-page">
      <Card title="上传考勤">
        <Form
          layout="inline"
          initialValues={{ year: defaultYear, month: defaultMonth, mode: 'NEW' }}
          onFinish={submitUpload}
        >
          <Form.Item name="year" label="年份" rules={[{ required: true }]}>
            <InputNumber min={2000} max={2100} style={{ width: 110 }} />
          </Form.Item>
          <Form.Item name="month" label="月份" rules={[{ required: true }]}>
            <Select style={{ width: 100 }} options={monthOptions} />
          </Form.Item>
          <Form.Item name="mode" label="方式" rules={[{ required: true }]}>
            <Select style={{ width: 130 }} options={[
              { value: 'NEW', label: '新增考勤' },
              { value: 'OVERWRITE', label: '覆盖上传' },
              { value: 'INCREMENTAL', label: '增量/修改' }
            ]} />
          </Form.Item>
          <Form.Item label="文件">
            <Upload
              accept=".xlsx,.xls"
              beforeUpload={() => false}
              fileList={fileList}
              maxCount={1}
              onChange={({ fileList: list }) => setFileList(list)}
            >
              <Button icon={<UploadOutlined />}>选择 Excel</Button>
            </Upload>
          </Form.Item>
          <Form.Item>
            <Button type="primary" htmlType="submit" loading={uploading} data-testid="attendance-upload-submit">上传</Button>
          </Form.Item>
          <Form.Item>
            <Space>
              <Button icon={<DownloadOutlined />} onClick={() => openDownload('/internal/admin/attendance/template')}>考勤模板</Button>
              <Button icon={<DownloadOutlined />} onClick={() => openDownload('/internal/admin/attendance/penalty-template')}>异常模板</Button>
            </Space>
          </Form.Item>
        </Form>
      </Card>

      <Card title="考勤批次" style={{ marginTop: 16 }}>
        <Space wrap style={{ marginBottom: 12 }}>
          <InputNumber
            placeholder="年份"
            value={filters.year}
            onChange={(year) => setFilters((old) => ({ ...old, year }))}
            style={{ width: 110 }}
          />
          <Select
            placeholder="月份"
            allowClear
            value={filters.month}
            onChange={(month) => setFilters((old) => ({ ...old, month }))}
            style={{ width: 110 }}
            options={monthOptions}
          />
          <Button type="primary" onClick={() => batches.search(filters)}>查询</Button>
          <Button onClick={resetFilters}>重置</Button>
        </Space>
        <Table
          rowKey="id"
          {...batches.tableProps}
          columns={[
            { title: '序号', width: 70, render: (_, row, index) => (batches.query.page - 1) * batches.query.size + index + 1 },
            { title: '考勤年份', dataIndex: 'batchYear', width: 100 },
            {
              title: '考勤月份',
              dataIndex: 'batchMonth',
              width: 120,
              render: (v, row) => <Space>{v}{row.latest ? <Tag color="blue">最新</Tag> : null}</Space>
            },
            { title: '上传人数', dataIndex: 'recordCount', width: 100 },
            { title: '已确认人数', dataIndex: 'confirmedCount', width: 100 },
            { title: '阅读未确认人数', dataIndex: 'readCount', width: 130 },
            { title: '未阅读人数', dataIndex: 'unreadCount', width: 100 },
            {
              title: '操作',
              render: (_, row) => (
                <Space wrap>
                  <Button size="small" onClick={() => setRecordBatch(row)} data-testid="attendance-records-open">明细</Button>
                  <Button size="small" onClick={() => setPenaltyBatch(row)}>异常</Button>
                  {row.latest ? (
                    <>
                      <Button size="small" onClick={() => remind(row, 'ATTENDANCE')}>提醒</Button>
                      <Button size="small" danger onClick={() => remind(row, 'ABNORMAL')}>异常提醒</Button>
                    </>
                  ) : null}
                  <Button size="small" onClick={() => openDownload(`/internal/admin/attendance/batches/export?id=${row.id}`)}>导出</Button>
                </Space>
              )
            }
          ]}
        />
      </Card>

      {recordBatch ? (
        <RecordsModal batch={recordBatch} columns={columns} onClose={() => setRecordBatch(null)} />
      ) : null}
      {penaltyBatch ? (
        <PenaltiesModal batch={penaltyBatch} columns={columns} onClose={() => setPenaltyBatch(null)} />
      ) : null}
    </div>
  );
}
