import React, { useState } from 'react';
import { Button, Card, Input, Modal, Select, Space, Table, Tag, message } from 'antd';
import api from '../api';
import CodeTag from '../components/CodeTag';
import usePagedList from '../hooks/usePagedList';
import { formatTime, messageType } from '../labels';

export default function MyMessages() {
  const messages = usePagedList('/external/my/messages');
  const [selected, setSelected] = useState(null);
  const [keyword, setKeyword] = useState('');
  const [status, setStatus] = useState('');

  const open = async (record) => {
    setSelected(record);
    if (!record.readFlag) {
      await api.post('/external/my/messages/read', null, { params: { id: record.id } });
      messages.reload();
    }
  };

  const readAll = async () => {
    await api.post('/external/my/messages/read-all');
    message.success('已全部标记为已读');
    messages.reload();
  };

  return (
    <Card
      data-testid="my-messages-page"
      title="消息通知"
      extra={<Button onClick={readAll}>全部已读</Button>}
    >
      <Space wrap style={{ marginBottom: 12 }}>
        <Input.Search
          placeholder="标题检索"
          allowClear
          value={keyword}
          onChange={(e) => setKeyword(e.target.value)}
          onSearch={(value) => messages.search({ keyword: value, status })}
          style={{ width: 260 }}
          data-testid="message-keyword"
        />
        <Select
          value={status}
          style={{ width: 130 }}
          onChange={(value) => setStatus(value)}
          options={[
            { value: '', label: '全部' },
            { value: 'UNREAD', label: '未阅读' },
            { value: 'READ', label: '已阅读' }
          ]}
          data-testid="message-status"
        />
        <Button
          type="primary"
          onClick={() => messages.search({ keyword, status })}
        >
          查询
        </Button>
        <Button
          onClick={() => {
            setKeyword('');
            setStatus('');
            messages.search({ keyword: '', status: '' });
          }}
        >
          重置
        </Button>
      </Space>
      <Table
        rowKey="id"
        {...messages.tableProps}
        onRow={(record) => ({ onClick: () => open(record), style: { cursor: 'pointer' } })}
        columns={[
          { title: '序号', width: 70, render: (_, __, index) => (messages.query.page - 1) * messages.query.size + index + 1 },
          {
            title: '标题',
            dataIndex: 'title',
            render: (v, row) => <span style={{ fontWeight: row.readFlag ? 400 : 600 }}>{v}</span>
          },
          {
            title: '类型',
            dataIndex: 'type',
            width: 120,
            render: (v) => <CodeTag map={messageType} value={v} />
          },
          {
            title: '发布日期',
            dataIndex: 'createdAt',
            width: 130,
            render: (v) => (v ? String(v).slice(0, 10) : '-')
          },
          {
            title: '状态',
            dataIndex: 'readFlag',
            width: 100,
            render: (v) => (v ? <Tag>已读</Tag> : <Tag color="red">未读</Tag>)
          },
          {
            title: '操作',
            width: 120,
            render: (_, row) => (
              <Button size="small" type="link" onClick={(e) => { e.stopPropagation(); open(row); }}>
                详情/阅读
              </Button>
            )
          }
        ]}
      />
      <Modal
        title={selected?.title}
        open={!!selected}
        onCancel={() => setSelected(null)}
        footer={<Button onClick={() => setSelected(null)}>关闭</Button>}
        width={640}
      >
        <Space direction="vertical" style={{ width: '100%' }}>
          <CodeTag map={messageType} value={selected?.type} />
          <div style={{ whiteSpace: 'pre-wrap', lineHeight: 1.8 }}>{selected?.content}</div>
          <div className="muted">{formatTime(selected?.createdAt)}</div>
        </Space>
      </Modal>
    </Card>
  );
}
