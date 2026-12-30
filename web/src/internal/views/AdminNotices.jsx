import React, { useEffect, useState } from 'react';
import {
  Alert, Button, Card, Checkbox, Form, Input, Modal, Select, Space, Table, Upload, message
} from 'antd';
import api, { BATCH_TIMEOUT, openDownload } from '../api';
import CodeTag from '../components/CodeTag';
import usePagedList from '../hooks/usePagedList';
import { formatTime, noticeStatus, noticeTarget } from '../labels';

const mergeUsers = (base, extra) => [...base, ...extra.filter((item) => !base.some((user) => user.id === item.id))];

export default function AdminNotices() {
  const notices = usePagedList('/internal/admin/notices');
  const [templates, setTemplates] = useState([]);
  const [departments, setDepartments] = useState([]);
  const [users, setUsers] = useState([]);
  const [wecom, setWecom] = useState(null);
  const [publishOpen, setPublishOpen] = useState(false);
  const [publishForm] = Form.useForm();
  const targetType = Form.useWatch('targetType', publishForm);

  // 员工按关键字向后端搜索; 已选中的人保留在选项里, 才能显示姓名
  const searchUsers = async (keyword) => {
    const found = await api.get('/internal/admin/notices/recipients', { params: { keyword } });
    const selected = publishForm.getFieldValue('targetIds') || [];
    setUsers((old) => mergeUsers(old.filter((user) => selected.includes(user.id)), found));
  };

  useEffect(() => {
    api.get('/internal/admin/templates').then(setTemplates);
    api.get('/internal/admin/departments').then(setDepartments);
    api.get('/internal/admin/wecom/status').then(setWecom).catch(() => {});
  }, []);

  const publish = async (values) => {
    const payload = {
      ...values,
      targetIds: Array.isArray(values.targetIds) ? values.targetIds.join(',') : values.targetIds
    };
    Modal.confirm({
      title: '是否发布通知',
      okText: '确定',
      cancelText: '取消',
      onOk: async () => {
        const result = await api.post('/internal/admin/notices', payload, { timeout: BATCH_TIMEOUT });
        message.success(`通知已发布，目标 ${result.targetCount} 人`);
        setPublishOpen(false);
        publishForm.resetFields();
        notices.search({});
        if (values.saveAsTemplate) api.get('/internal/admin/templates').then(setTemplates);
      }
    });
  };

  // 导入的名单与手工选择合并, 不重复
  const importRecipients = async (file) => {
    const formData = new FormData();
    formData.append('file', file);
    const imported = await api.post('/internal/admin/notices/recipients/import', formData, { timeout: BATCH_TIMEOUT });
    setUsers((old) => mergeUsers(old, imported));
    const selected = publishForm.getFieldValue('targetIds') || [];
    publishForm.setFieldsValue({ targetIds: [...new Set([...selected, ...imported.map((item) => item.id)])] });
    message.success(`已导入 ${imported.length} 人`);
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
      <Space style={{ marginBottom: 12 }}>
        <Button type="primary" onClick={() => { publishForm.resetFields(); setPublishOpen(true); }}>发布通知</Button>
      </Space>
      <Table
        rowKey="id"
        {...notices.tableProps}
        columns={[
          { title: '标题', dataIndex: 'title' },
          { title: '目标', dataIndex: 'targetType', width: 100, render: (v) => <CodeTag map={noticeTarget} value={v} /> },
          { title: '状态', dataIndex: 'status', width: 100, render: (v) => <CodeTag map={noticeStatus} value={v} /> },
          { title: '发布时间', dataIndex: 'createdAt', width: 180, render: formatTime }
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
              options={templates.map((item) => ({ value: item.id, label: item.title }))}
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
            <Select
              onChange={(value) => {
                publishForm.setFieldsValue({ targetIds: [] });
                if (value === 'USER') searchUsers('');
              }}
              options={[
                { value: 'ALL', label: '全员发送' },
                { value: 'DEPT', label: '按部门发送' },
                { value: 'USER', label: '指定员工发送' }
              ]}
            />
          </Form.Item>
          {targetType && targetType !== 'ALL' ? (
            <Form.Item name="targetIds" label={targetType === 'DEPT' ? '选择部门' : '选择员工'} rules={[{ required: true }]}>
              <Select
                mode="multiple"
                showSearch
                maxTagCount={100}
                placeholder={targetType === 'USER' ? '输入工号或姓名搜索' : undefined}
                optionFilterProp="label"
                filterOption={targetType !== 'USER'}
                onSearch={targetType === 'USER' ? searchUsers : undefined}
                options={targetOptions()}
              />
            </Form.Item>
          ) : null}
          {targetType === 'USER' ? (
            <Space style={{ marginBottom: 16 }}>
              <Upload
                accept=".xlsx,.xls"
                showUploadList={false}
                beforeUpload={(file) => {
                  importRecipients(file).catch(() => {});
                  return false;
                }}
              >
                <Button data-testid="notice-recipients-import">批量导入</Button>
              </Upload>
              <Button type="link" onClick={() => openDownload('/internal/admin/notices/recipients/template')}>
                下载名单模板
              </Button>
            </Space>
          ) : null}
          <Form.Item name="saveAsTemplate" label="同时存为模板" valuePropName="checked">
            <Checkbox>保存为模板</Checkbox>
          </Form.Item>
          <Button type="primary" htmlType="submit" block data-testid="notice-publish-submit">发布</Button>
        </Form>
      </Modal>
    </Card>
  );
}
