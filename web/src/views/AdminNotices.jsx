import React, { useEffect, useState } from 'react';
import {
  Alert, Button, Card, Checkbox, Form, Input, Modal, Select, Space, Table, Tabs, Tag, message
} from 'antd';
import api from '../api';

export default function AdminNotices({ tab }) {
  const [activeTab, setActiveTab] = useState(tab || 'notices');
  const [notices, setNotices] = useState([]);
  const [noticePage, setNoticePage] = useState(1);
  const [noticeSize, setNoticeSize] = useState(10);
  const [noticeTotal, setNoticeTotal] = useState(0);
  const [templates, setTemplates] = useState([]);
  const [templateKeyword, setTemplateKeyword] = useState('');
  const [templateStatus, setTemplateStatus] = useState('ALL');
  const [departments, setDepartments] = useState([]);
  const [users, setUsers] = useState([]);
  const [wecom, setWecom] = useState(null);
  const [publishOpen, setPublishOpen] = useState(false);
  const [templateOpen, setTemplateOpen] = useState(false);
  const [editingTemplate, setEditingTemplate] = useState(null);
  const [publishForm] = Form.useForm();
  const [templateForm] = Form.useForm();
  const targetType = Form.useWatch('targetType', publishForm);

  const loadNotices = async (page = noticePage, size = noticeSize) => {
    const data = await api.get('/admin/notices', { params: { page, size } });
    setNotices(data.records || []);
    setNoticeTotal(data.total || 0);
  };

  const loadTemplates = async (keyword = templateKeyword, status = templateStatus) => {
    setTemplates(await api.get('/admin/templates', { params: { keyword, status } }));
  };

  const loadOptions = async () => {
    const [deptList, userData] = await Promise.all([
      api.get('/admin/departments'),
      api.get('/admin/users?page=1&size=1000')
    ]);
    setDepartments(deptList || []);
    setUsers(userData.records || []);
  };

  useEffect(() => {
    setActiveTab(tab || 'notices');
  }, [tab]);

  useEffect(() => {
    loadNotices(1, noticeSize);
    loadTemplates();
    loadOptions();
    api.get('/admin/wecom/status').then(setWecom).catch(() => {});
  }, []);

  const publish = async (values) => {
    const payload = {
      ...values,
      targetIds: Array.isArray(values.targetIds) ? values.targetIds.join(',') : values.targetIds
    };
    const result = await api.post('/admin/notices', payload);
    message.success(`通知已发布，目标 ${result.targetCount} 人`);
    setPublishOpen(false);
    publishForm.resetFields();
    loadNotices(1, noticeSize);
  };

  const openTemplate = (record) => {
    setEditingTemplate(record || null);
    setTemplateOpen(true);
    if (record) {
      templateForm.setFieldsValue({ title: record.title, content: record.content });
    } else {
      templateForm.resetFields();
    }
  };

  const saveTemplate = async (values) => {
    if (editingTemplate) {
      await api.post(`/admin/templates/${editingTemplate.id}`, values);
    } else {
      await api.post('/admin/templates', values);
    }
    message.success('模板已保存');
    setTemplateOpen(false);
    loadTemplates();
  };

  const disableTemplate = async (id) => {
    await api.post(`/admin/templates/${id}/disable`);
    message.success('模板已停用');
    loadTemplates();
  };

  const restoreTemplate = async (id) => {
    await api.post(`/admin/templates/${id}/restore`);
    message.success('模板已恢复');
    loadTemplates();
  };

  const applyTemplate = (id) => {
    const template = templates.find((item) => item.id === id);
    if (template) {
      publishForm.setFieldsValue({ title: template.title, content: template.content });
    }
  };

  const targetOptions = () => {
    if (targetType === 'DEPT') {
      return departments.map((item) => ({ value: item.id, label: `${item.code} ${item.name}` }));
    }
    if (targetType === 'USER') {
      return users.map((item) => ({ value: item.id, label: `${item.employeeNo} ${item.name}` }));
    }
    return [];
  };

  return (
    <Card data-testid="admin-notices-page">
      {wecom ? (
        <Alert
          data-testid="wecom-status"
          style={{ marginBottom: 12 }}
          type={wecom.ready ? 'success' : wecom.enabled ? 'warning' : 'info'}
          showIcon
          message={wecom.ready
            ? `企业微信推送已启用, AgentID ${wecom.agentId}`
            : wecom.enabled
              ? '企业微信已开启但配置不完整'
              : '企业微信推送未启用, 当前仅发送站内消息'}
        />
      ) : null}
      <Tabs
        activeKey={activeTab}
        onChange={setActiveTab}
        items={[
          {
            key: 'notices',
            label: '通知列表',
            children: (
              <>
                <Space style={{ marginBottom: 12 }}>
                  <Button type="primary" onClick={() => { publishForm.resetFields(); setPublishOpen(true); }}>发布通知</Button>
                </Space>
                <Table
                  rowKey="id"
                  dataSource={notices}
                  pagination={{
                    current: noticePage,
                    pageSize: noticeSize,
                    total: noticeTotal,
                    onChange: (p, s) => {
                      setNoticePage(p);
                      setNoticeSize(s);
                      loadNotices(p, s);
                    }
                  }}
                  columns={[
                    { title: '标题', dataIndex: 'title' },
                    { title: '目标', dataIndex: 'targetType', width: 100, render: (v) => <Tag color="blue">{v}</Tag> },
                    { title: '状态', dataIndex: 'status', width: 100, render: (v) => <Tag color="green">{v}</Tag> },
                    { title: '发布时间', dataIndex: 'createdAt', width: 180 }
                  ]}
                />
              </>
            )
          },
          {
            key: 'templates',
            label: '通知模板',
            children: (
              <>
                <Space wrap style={{ marginBottom: 12 }}>
                  <Button type="primary" onClick={() => openTemplate(null)}>新建模板</Button>
                  <Input.Search
                    placeholder="模板标题"
                    allowClear
                    onSearch={(value) => {
                      setTemplateKeyword(value);
                      loadTemplates(value, templateStatus);
                    }}
                    style={{ width: 220 }}
                  />
                  <Select
                    value={templateStatus}
                    style={{ width: 120 }}
                    onChange={(value) => {
                      setTemplateStatus(value);
                      loadTemplates(templateKeyword, value);
                    }}
                    options={[
                      { value: 'ALL', label: '全部' },
                      { value: 'ACTIVE', label: '有效' },
                      { value: 'DISABLED', label: '失效' }
                    ]}
                  />
                </Space>
                <Table
                  rowKey="id"
                  dataSource={templates}
                  pagination={false}
                  columns={[
                    { title: '标题', dataIndex: 'title' },
                    { title: '内容', dataIndex: 'content' },
                    { title: '状态', dataIndex: 'status', width: 100, render: (v) => <Tag>{v}</Tag> },
                    {
                      title: '操作',
                      width: 160,
                      render: (_, row) => (
                        <Space>
                          <Button size="small" onClick={() => openTemplate(row)}>编辑</Button>
                          {row.status === 'ACTIVE' ? (
                            <Button size="small" danger onClick={() => disableTemplate(row.id)}>停用</Button>
                          ) : (
                            <Button size="small" onClick={() => restoreTemplate(row.id)}>恢复</Button>
                          )}
                        </Space>
                      )
                    }
                  ]}
                />
              </>
            )
          }
        ]}
      />

      <Modal
        title="发布通知"
        open={publishOpen}
        onCancel={() => setPublishOpen(false)}
        footer={null}
        width={680}
      >
        <Form
          form={publishForm}
          layout="vertical"
          initialValues={{ targetType: 'ALL', saveAsTemplate: false }}
          onFinish={publish}
        >
          <Form.Item name="templateId" label="通知模板">
            <Select
              allowClear
              placeholder="选择模板后自动带入标题和内容"
              options={templates.filter((item) => item.status === 'ACTIVE').map((item) => ({ value: item.id, label: item.title }))}
              onChange={applyTemplate}
            />
          </Form.Item>
          <Form.Item name="title" label="标题" rules={[{ required: true, message: '请输入标题' }]}>
            <Input maxLength={100} showCount />
          </Form.Item>
          <Form.Item name="content" label="内容" rules={[{ required: true, message: '请输入内容' }]}>
            <Input.TextArea rows={6} maxLength={10000} showCount />
          </Form.Item>
          <Form.Item name="targetType" label="发送范围" rules={[{ required: true }]}>
            <Select options={[
              { value: 'ALL', label: '全员发送' },
              { value: 'DEPT', label: '按部门发送' },
              { value: 'USER', label: '指定员工发送' }
            ]} />
          </Form.Item>
          {targetType && targetType !== 'ALL' ? (
            <Form.Item name="targetIds" label={targetType === 'DEPT' ? '选择部门' : '选择员工'} rules={[{ required: true }]}>
              <Select mode="multiple" showSearch optionFilterProp="label" options={targetOptions()} />
            </Form.Item>
          ) : null}
          <Form.Item name="saveAsTemplate" label="同时存为模板" valuePropName="checked">
            <Checkbox>保存为模板</Checkbox>
          </Form.Item>
          <Button type="primary" htmlType="submit" block data-testid="notice-publish-submit">发布</Button>
        </Form>
      </Modal>

      <Modal
        title={editingTemplate ? '编辑模板' : '新建模板'}
        open={templateOpen}
        onCancel={() => setTemplateOpen(false)}
        footer={null}
      >
        <Form form={templateForm} layout="vertical" onFinish={saveTemplate}>
          <Form.Item name="title" label="标题" rules={[{ required: true }]}>
            <Input maxLength={200} showCount />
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
