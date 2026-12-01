import React, { useEffect, useState } from 'react';
import { Button, Card, Input, Select, Space, Table, Tag, Tooltip } from 'antd';
import api from '../api';
import { formatTime } from '../labels';

const actionText = { IMPORT: '导入', EXPORT: '导出', DOWNLOAD: '下载原文件' };
const bizText = { ATTENDANCE: '考勤清单', PENALTY: '考勤异常清单', OFFLINE_SIGNATURE: '线下签字', NOTICE_RECIPIENT: '通知名单' };
const toOptions = (map) => Object.entries(map).map(([value, label]) => ({ value, label }));

const formatSize = (bytes) => {
  if (bytes == null) return '-';
  return bytes < 1024 ? `${bytes} B` : `${(bytes / 1024).toFixed(1)} KB`;
};

export default function AdminTransfers() {
  const [rows, setRows] = useState([]);
  const [total, setTotal] = useState(0);
  const [loading, setLoading] = useState(false);
  const [query, setQuery] = useState({ page: 1, size: 10 });

  useEffect(() => {
    setLoading(true);
    api.get('/admin/transfers', { params: query })
      .then((data) => {
        setRows(data.records || []);
        setTotal(data.total);
      })
      .finally(() => setLoading(false));
  }, [query]);

  const filter = (patch) => setQuery((old) => ({ ...old, ...patch, page: 1 }));

  return (
    <div data-testid="admin-transfers-page">
      <Card title="导入导出记录">
        <Space wrap style={{ marginBottom: 12 }}>
          <Select allowClear placeholder="动作" style={{ width: 140 }} options={toOptions(actionText)}
            onChange={(action) => filter({ action })} />
          <Select allowClear placeholder="业务" style={{ width: 160 }} options={toOptions(bizText)}
            onChange={(bizType) => filter({ bizType })} />
          <Select allowClear placeholder="结果" style={{ width: 120 }}
            options={[{ value: true, label: '成功' }, { value: false, label: '失败' }]}
            onChange={(success) => filter({ success })} />
          <Input.Search allowClear placeholder="操作人 / 文件名" style={{ width: 240 }}
            onSearch={(keyword) => filter({ keyword })} />
        </Space>
        <Table
          rowKey="id"
          size="small"
          loading={loading}
          dataSource={rows}
          scroll={{ x: 'max-content' }}
          pagination={{
            current: query.page,
            pageSize: query.size,
            total,
            showSizeChanger: true,
            onChange: (page, size) => setQuery((old) => ({ ...old, page, size }))
          }}
          columns={[
            { title: '时间', dataIndex: 'createdAt', width: 170, render: formatTime },
            { title: '操作人', width: 150, render: (_, row) => `${row.operatorName}（${row.operatorNo}）` },
            { title: '动作', dataIndex: 'action', width: 100, render: (v) => actionText[v] || v },
            { title: '业务', dataIndex: 'bizType', width: 120, render: (v) => bizText[v] || v },
            { title: '说明', dataIndex: 'description' },
            {
              title: '文件名',
              dataIndex: 'fileName',
              render: (v, row) => <Tooltip title={row.sha256 ? `SHA-256: ${row.sha256}` : null}>{v || '-'}</Tooltip>
            },
            { title: '大小', dataIndex: 'fileSize', width: 90, render: formatSize },
            { title: '行数', dataIndex: 'rowCount', width: 70 },
            {
              title: '结果',
              dataIndex: 'success',
              width: 80,
              render: (v) => <Tag color={v ? 'success' : 'error'}>{v ? '成功' : '失败'}</Tag>
            },
            { title: '失败原因', dataIndex: 'errorMessage' },
            {
              title: '操作',
              width: 110,
              fixed: 'right',
              render: (_, row) => (row.downloadable ? (
                <Button size="small" onClick={() => window.open(`/api/admin/transfers/file?id=${row.id}`, '_blank')}>
                  下载原文件
                </Button>
              ) : null)
            }
          ]}
        />
      </Card>
    </div>
  );
}
