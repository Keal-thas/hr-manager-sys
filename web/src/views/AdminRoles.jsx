import React, { useEffect, useState } from 'react';
import { Button, Card, Form, Input, Modal, Popconfirm, Space, Table, TreeSelect, message } from 'antd';
import api from '../api';
import CodeTag from '../components/CodeTag';
import { accountStatus } from '../labels';

export default function AdminRoles() {
  const [roles, setRoles] = useState([]);
  const [menus, setMenus] = useState([]);
  const [open, setOpen] = useState(false);
  const [editing, setEditing] = useState(null);
  const [form] = Form.useForm();

  const load = async () => {
    setRoles(await api.get('/internal/admin/roles'));
  };

  useEffect(() => {
    load();
    api.get('/internal/admin/menus').then(setMenus);
  }, []);

  const edit = (record) => {
    setEditing(record || null);
    setOpen(true);
    if (record) {
      form.setFieldsValue({
        code: record.code,
        name: record.name,
        permissions: record.permissions ? record.permissions.split(',') : []
      });
    } else {
      form.resetFields();
    }
  };

  const save = async (values) => {
    const payload = { ...values, permissions: (values.permissions || []).join(',') };
    if (editing) {
      await api.post('/internal/admin/roles/update', payload, { params: { id: editing.id } });
    } else {
      await api.post('/internal/admin/roles', payload);
    }
    message.success('角色已保存');
    setOpen(false);
    load();
  };

  const disable = async (id) => {
    await api.post('/internal/admin/roles/disable', null, { params: { id } });
    message.success('角色已停用');
    load();
  };

  const enable = async (id) => {
    await api.post('/internal/admin/roles/update', { status: 'ACTIVE' }, { params: { id } });
    message.success('角色已启用');
    load();
  };

  return (
    <Card data-testid="admin-system-page">
      <Space style={{ marginBottom: 12 }}>
        <Button type="primary" onClick={() => edit(null)}>新增角色</Button>
      </Space>
      <Table
        rowKey="id"
        dataSource={roles}
        pagination={false}
        columns={[
          { title: '编码', dataIndex: 'code', width: 140 },
          { title: '名称', dataIndex: 'name', width: 160 },
          { title: '权限', dataIndex: 'permissions' },
          { title: '状态', dataIndex: 'status', width: 100, render: (v) => <CodeTag map={accountStatus} value={v} /> },
          {
            title: '操作',
            width: 160,
            render: (_, row) => (
              <Space>
                <Button size="small" onClick={() => edit(row)}>编辑</Button>
                {row.status === 'ACTIVE' ? (
                  <Popconfirm title="确认停用该角色？" onConfirm={() => disable(row.id)}>
                    <Button size="small" danger>停用</Button>
                  </Popconfirm>
                ) : (
                  <Button size="small" onClick={() => enable(row.id)}>启用</Button>
                )}
              </Space>
            )
          }
        ]}
      />

      <Modal title={editing ? '编辑角色' : '新增角色'} open={open} onCancel={() => setOpen(false)} footer={null}>
        <Form form={form} layout="vertical" onFinish={save}>
          <Form.Item name="code" label="角色编码" rules={[{ required: true }]}>
            <Input disabled={!!editing} />
          </Form.Item>
          <Form.Item name="name" label="角色名称" rules={[{ required: true }]}>
            <Input />
          </Form.Item>
          <Form.Item name="permissions" label="权限菜单">
            <TreeSelect
              treeCheckable
              treeDefaultExpandAll
              showCheckedStrategy={TreeSelect.SHOW_CHILD}
              treeData={menus}
              fieldNames={{ label: 'name', value: 'code', children: 'children' }}
            />
          </Form.Item>
          <Button type="primary" htmlType="submit" block>保存</Button>
        </Form>
      </Modal>
    </Card>
  );
}
