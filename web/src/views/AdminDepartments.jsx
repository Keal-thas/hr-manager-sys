import React, { useEffect, useState } from 'react';
import { Button, Card, Form, Input, InputNumber, Modal, Popconfirm, Select, Space, Table, message } from 'antd';
import api from '../api';

export default function AdminDepartments() {
  const [tree, setTree] = useState([]);
  const [departments, setDepartments] = useState([]);
  const [expanded, setExpanded] = useState([]);
  const [open, setOpen] = useState(false);
  const [editing, setEditing] = useState(null);
  const [form] = Form.useForm();

  const load = async () => {
    const [nextTree, flat] = await Promise.all([
      api.get('/internal/admin/departments/tree'),
      api.get('/internal/admin/departments')
    ]);
    setTree(nextTree);
    setDepartments(flat);
    // 数据异步到达, defaultExpandAllRows 不生效, 载入后展开全部
    setExpanded(flat.map((item) => item.id));
  };

  useEffect(() => {
    load();
  }, []);

  const edit = (record) => {
    setEditing(record || null);
    setOpen(true);
    if (record) {
      form.setFieldsValue({ name: record.name, sort: record.sort });
    } else {
      form.resetFields();
    }
  };

  const save = async (values) => {
    if (editing) {
      await api.post('/internal/admin/departments/update', values, { params: { id: editing.id } });
    } else {
      await api.post('/internal/admin/departments', values);
    }
    message.success('部门已保存');
    setOpen(false);
    load();
  };

  const remove = async (id) => {
    await api.post('/internal/admin/departments/delete', null, { params: { id } });
    message.success('部门已删除');
    load();
  };

  return (
    <Card data-testid="admin-system-page">
      <Space style={{ marginBottom: 12 }}>
        <Button type="primary" onClick={() => edit(null)}>新增部门</Button>
      </Space>
      <Table
        rowKey="id"
        dataSource={tree}
        pagination={false}
        expandable={{ expandedRowKeys: expanded, onExpandedRowsChange: setExpanded }}
        columns={[
          { title: '部门编码', dataIndex: 'code', width: 150 },
          { title: '部门名称', dataIndex: 'name' },
          { title: '层级', dataIndex: 'level', width: 90 },
          { title: '排序', dataIndex: 'sort', width: 90 },
          {
            title: '操作',
            width: 180,
            render: (_, row) => (
              <Space>
                <Button size="small" onClick={() => edit(row)}>编辑</Button>
                <Popconfirm title="确认删除该部门？" onConfirm={() => remove(row.id)}>
                  <Button size="small" danger>删除</Button>
                </Popconfirm>
              </Space>
            )
          }
        ]}
      />

      <Modal title={editing ? '编辑部门' : '新增部门'} open={open} onCancel={() => setOpen(false)} footer={null}>
        <Form form={form} layout="vertical" onFinish={save}>
          <Form.Item name="name" label="部门名称" rules={[{ required: true }]}>
            <Input />
          </Form.Item>
          {!editing ? (
            <Form.Item name="parentId" label="上级部门">
              <Select
                allowClear
                placeholder="不选表示一级部门"
                options={departments.map((item) => ({ value: item.id, label: `${item.code} ${item.name}` }))}
              />
            </Form.Item>
          ) : null}
          <Form.Item name="sort" label="排序">
            <InputNumber min={0} style={{ width: '100%' }} />
          </Form.Item>
          <Button type="primary" htmlType="submit" block>保存</Button>
        </Form>
      </Modal>
    </Card>
  );
}
