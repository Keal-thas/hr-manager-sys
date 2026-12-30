import React, { useEffect, useState } from 'react';
import { Button, Card, Form, Input, Modal, Select, Space, Table, message } from 'antd';
import api from '../api';
import CodeTag from '../components/CodeTag';
import { templateStatus, toOptions } from '../labels';

export default function AdminTemplates() {
  const [templates, setTemplates] = useState([]);
  const [filters, setFilters] = useState({ keyword: '', status: 'ALL' });
  const [open, setOpen] = useState(false);
  const [editing, setEditing] = useState(null);
  const [form] = Form.useForm();

  const load = async () => {
    setTemplates(await api.get('/internal/admin/templates', { params: filters }));
  };

  useEffect(() => {
    load();
  }, [filters]);

  const edit = (record) => {
    setEditing(record || null);
    setOpen(true);
    if (record) {
      form.setFieldsValue({ title: record.title, content: record.content });
    } else {
      form.resetFields();
    }
  };

  const save = async (values) => {
    if (editing) {
      await api.post('/internal/admin/templates/update', values, { params: { id: editing.id } });
    } else {
      await api.post('/internal/admin/templates', values);
    }
    message.success('模板已保存');
    setOpen(false);
    load();
  };

  const disable = async (id) => {
    await api.post('/internal/admin/templates/disable', null, { params: { id } });
    message.success('模板已停用');
    load();
  };

  const restore = async (id) => {
    await api.post('/internal/admin/templates/restore', null, { params: { id } });
    message.success('模板已恢复');
    load();
  };

  return (
    <Card data-testid="admin-notices-page">
      <Space wrap style={{ marginBottom: 12 }}>
        <Button type="primary" onClick={() => edit(null)}>新建模板</Button>
        <Input.Search
          placeholder="模板标题"
          allowClear
          onSearch={(keyword) => setFilters((old) => ({ ...old, keyword }))}
          style={{ width: 220 }}
        />
        <Select
          value={filters.status}
          style={{ width: 120 }}
          onChange={(status) => setFilters((old) => ({ ...old, status }))}
          options={[{ value: 'ALL', label: '全部' }, ...toOptions(templateStatus)]}
        />
      </Space>
      <Table
        rowKey="id"
        dataSource={templates}
        pagination={false}
        columns={[
          { title: '标题', dataIndex: 'title' },
          { title: '内容', dataIndex: 'content' },
          { title: '状态', dataIndex: 'status', width: 100, render: (v) => <CodeTag map={templateStatus} value={v} /> },
          {
            title: '操作',
            width: 160,
            render: (_, row) => (
              <Space>
                <Button size="small" onClick={() => edit(row)}>编辑</Button>
                {row.status === 'ACTIVE' ? (
                  <Button size="small" danger onClick={() => disable(row.id)}>停用</Button>
                ) : (
                  <Button size="small" onClick={() => restore(row.id)}>恢复</Button>
                )}
              </Space>
            )
          }
        ]}
      />

      <Modal title={editing ? '编辑模板' : '新建模板'} open={open} onCancel={() => setOpen(false)} footer={null}>
        <Form form={form} layout="vertical" onFinish={save}>
          <Form.Item name="title" label="标题" rules={[{ required: true }]}>
            <Input maxLength={100} showCount />
          </Form.Item>
          <Form.Item name="content" label="内容" rules={[{ required: true }]}>
            <Input.TextArea rows={6} maxLength={10000} showCount />
          </Form.Item>
          <Button type="primary" htmlType="submit" block>保存</Button>
        </Form>
      </Modal>
    </Card>
  );
}
