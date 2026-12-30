import React, { useEffect, useState } from 'react';
import { Button, Card, Form, Input, Modal, Popconfirm, Select, Space, Table, message } from 'antd';
import api from '../api';
import CodeTag from '../components/CodeTag';
import usePagedList from '../hooks/usePagedList';
import { DEFAULT_PASSWORD, accountStatus, toOptions } from '../labels';

export default function AdminUsers() {
  const users = usePagedList('/internal/admin/users');
  const [departments, setDepartments] = useState([]);
  const [roles, setRoles] = useState([]);
  const [open, setOpen] = useState(false);
  const [editing, setEditing] = useState(null);
  const [form] = Form.useForm();

  useEffect(() => {
    api.get('/internal/admin/departments').then(setDepartments);
    // 只能分配权限不超过自己的角色
    api.get('/internal/admin/users/roles').then(setRoles);
  }, []);

  const edit = (record) => {
    setEditing(record || null);
    setOpen(true);
    if (record) {
      const { employeeNo, name, departmentId, roleId, phone, email, wecomUserId, status } = record;
      form.setFieldsValue({ employeeNo, name, departmentId, roleId, phone, email, wecomUserId, status });
    } else {
      form.resetFields();
    }
  };

  const save = async (values) => {
    if (editing) {
      await api.post('/internal/admin/users/update', values, { params: { id: editing.id } });
    } else {
      await api.post('/internal/admin/users', values);
    }
    message.success('用户已保存');
    setOpen(false);
    users.reload();
  };

  const resetPassword = async (id) => {
    await api.post('/internal/admin/users/reset-password', {}, { params: { id } });
    message.success(`密码已重置为 ${DEFAULT_PASSWORD}`);
  };

  const toggle = async (record) => {
    await api.post('/internal/admin/users/status', {
      status: record.status === 'ACTIVE' ? 'DISABLED' : 'ACTIVE'
    }, { params: { id: record.id } });
    message.success('用户状态已更新');
    users.reload();
  };

  return (
    <Card data-testid="admin-system-page">
      <Space style={{ marginBottom: 12 }}>
        <Button type="primary" onClick={() => edit(null)}>新增用户</Button>
        <Input.Search placeholder="工号 / 姓名 / 手机号" allowClear onSearch={(keyword) => users.search({ keyword })} />
      </Space>
      <Table
        rowKey="id"
        {...users.tableProps}
        columns={[
          { title: '工号', dataIndex: 'employeeNo', width: 110 },
          { title: '姓名', dataIndex: 'name', width: 120 },
          { title: '部门', dataIndex: 'departmentName', width: 160 },
          { title: '角色', dataIndex: 'roleName', width: 130 },
          { title: '手机号', dataIndex: 'phone', width: 140 },
          { title: '企业微信', dataIndex: 'wecomUserId', width: 150, render: (v) => v || <span className="muted">跟随工号</span> },
          { title: '状态', dataIndex: 'status', width: 100, render: (v) => <CodeTag map={accountStatus} value={v} /> },
          {
            title: '操作',
            width: 280,
            render: (_, row) => (
              <Space wrap>
                <Button size="small" onClick={() => edit(row)}>编辑</Button>
                <Popconfirm title={`确认重置密码为 ${DEFAULT_PASSWORD}？`} onConfirm={() => resetPassword(row.id)}>
                  <Button size="small">重置密码</Button>
                </Popconfirm>
                <Popconfirm title="确认切换用户状态？" onConfirm={() => toggle(row)}>
                  <Button size="small" danger={row.status === 'ACTIVE'}>{row.status === 'ACTIVE' ? '停用' : '启用'}</Button>
                </Popconfirm>
              </Space>
            )
          }
        ]}
      />

      <Modal title={editing ? '编辑用户' : '新增用户'} open={open} onCancel={() => setOpen(false)} footer={null} width={620}>
        <Form form={form} layout="vertical" onFinish={save}>
          <Form.Item name="employeeNo" label="工号" rules={[{ required: true, pattern: /^\d+$/, message: '工号必须为数字' }]}>
            <Input disabled={!!editing} data-testid="user-employee-no" />
          </Form.Item>
          <Form.Item name="name" label="姓名" rules={[{ required: true }]}>
            <Input />
          </Form.Item>
          {!editing ? (
            <Form.Item name="password" label="初始密码" extra={`不填则使用 ${DEFAULT_PASSWORD}`}>
              <Input.Password />
            </Form.Item>
          ) : null}
          <Form.Item name="departmentId" label="部门" rules={[{ required: true }]}>
            <Select
              showSearch
              optionFilterProp="label"
              options={departments.map((item) => ({ value: item.id, label: `${item.code} ${item.name}` }))}
            />
          </Form.Item>
          <Form.Item name="roleId" label="角色" rules={[{ required: true }]}>
            <Select options={roles.map((item) => ({ value: item.id, label: item.name }))} />
          </Form.Item>
          <Form.Item name="phone" label="手机号">
            <Input />
          </Form.Item>
          <Form.Item name="email" label="邮箱">
            <Input />
          </Form.Item>
          <Form.Item name="wecomUserId" label="企业微信 UserID" extra="留空时使用工号作为 WeCom UserID">
            <Input placeholder="例如 ZhangSan" />
          </Form.Item>
          {editing ? (
            <Form.Item name="status" label="状态">
              <Select options={toOptions(accountStatus)} />
            </Form.Item>
          ) : null}
          <Button type="primary" htmlType="submit" block>保存</Button>
        </Form>
      </Modal>
    </Card>
  );
}
