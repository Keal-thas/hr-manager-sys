import React from 'react';
import { Button, Card, Input, Select, Space, Table, Tag, Tooltip } from 'antd';
import { openDownload } from '../api';
import CodeTag from '../components/CodeTag';
import usePagedList from '../hooks/usePagedList';
import { formatTime, toOptions, transferAction, transferBizType } from '../labels';

const formatSize = (bytes) => {
  if (bytes == null) return '-';
  return bytes < 1024 ? `${bytes} B` : `${(bytes / 1024).toFixed(1)} KB`;
};

export default function AdminTransfers() {
  const transfers = usePagedList('/internal/admin/transfers');

  return (
    <div data-testid="admin-transfers-page">
      <Card title="导入导出记录">
        <Space wrap style={{ marginBottom: 12 }}>
          <Select allowClear placeholder="动作" style={{ width: 140 }} options={toOptions(transferAction)}
            onChange={(action) => transfers.search({ action })} />
          <Select allowClear placeholder="业务" style={{ width: 160 }} options={toOptions(transferBizType)}
            onChange={(bizType) => transfers.search({ bizType })} />
          <Select allowClear placeholder="结果" style={{ width: 120 }}
            options={[{ value: true, label: '成功' }, { value: false, label: '失败' }]}
            onChange={(success) => transfers.search({ success })} />
          <Input.Search allowClear placeholder="操作人 / 文件名" style={{ width: 240 }}
            onSearch={(keyword) => transfers.search({ keyword })} />
        </Space>
        <Table
          rowKey="id"
          size="small"
          scroll={{ x: 'max-content' }}
          {...transfers.tableProps}
          columns={[
            { title: '时间', dataIndex: 'createdAt', width: 170, render: formatTime },
            { title: '操作人', width: 150, render: (_, row) => `${row.operatorName}（${row.operatorNo}）` },
            { title: '动作', dataIndex: 'action', width: 100, render: (v) => <CodeTag map={transferAction} value={v} /> },
            { title: '业务', dataIndex: 'bizType', width: 120, render: (v) => <CodeTag map={transferBizType} value={v} /> },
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
                <Button size="small" onClick={() => openDownload(`/internal/admin/transfers/file?id=${row.id}`)}>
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
