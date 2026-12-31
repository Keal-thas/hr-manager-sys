import React, { useEffect, useState } from 'react';
import { Button, Form, Input, Modal, Space, Spin, message } from 'antd';
import { LockOutlined } from '@ant-design/icons';
import api from './api';
import AppLayout from './layouts/AppLayout';
import ErrorBoundary from './components/ErrorBoundary';
import Login from './views/Login';
import Dashboard from './views/Dashboard';
import MyAttendance from './views/MyAttendance';
import MyMessages from './views/MyMessages';
import Profile from './views/Profile';
import AdminAttendance from './views/AdminAttendance';
import AdminNotices from './views/AdminNotices';
import AdminTemplates from './views/AdminTemplates';
import AdminDepartments from './views/AdminDepartments';
import AdminRoles from './views/AdminRoles';
import AdminUsers from './views/AdminUsers';
import AdminTransfers from './views/AdminTransfers';

const leafMenus = (menus) => menus.flatMap((item) => (item.children ? leafMenus(item.children) : [item]));

export default function App() {
  const [session, setSession] = useState(null);
  const [loading, setLoading] = useState(true);
  const [view, setView] = useState('dashboard');
  const [passwordForm] = Form.useForm();

  useEffect(() => {
    api.get('/external/auth/me')
      .then(setSession)
      .catch(() => {})
      .finally(() => setLoading(false));
    const unauthorized = () => setSession(null);
    window.addEventListener('app:unauthorized', unauthorized);
    return () => window.removeEventListener('app:unauthorized', unauthorized);
  }, []);

  const menus = session?.menus || [];
  const pages = leafMenus(menus);
  const title = pages.find((item) => item.code === view)?.name || '首页';

  useEffect(() => {
    if (pages.length && !pages.some((item) => item.code === view)) {
      setView(pages[0].code);
    }
  }, [session]);

  useEffect(() => {
    document.title = session ? `${title} · 人事综合管理系统` : '人事综合管理系统';
  }, [session, title]);

  const logout = async () => {
    try {
      await api.post('/internal/auth/logout');
    } finally {
      setSession(null);
    }
  };

  const changeInitialPassword = async (values) => {
    if (values.newPassword !== values.confirmPassword) {
      message.warning('两次输入的新密码不一致');
      return;
    }
    await api.post('/internal/auth/change-password', {
      oldPassword: values.oldPassword,
      newPassword: values.newPassword
    });
    const data = await api.get('/external/auth/me');
    setSession(data);
    message.success('密码已修改');
  };

  if (loading) {
    return (
      <div className="app-loading">
        <Space direction="vertical" align="center" size={12}>
          <Spin size="large" />
          <span className="muted">正在加载系统...</span>
        </Space>
      </div>
    );
  }

  if (!session) {
    return <Login onLogin={(data) => { setSession(data); setView('dashboard'); }} />;
  }

  const renderView = () => {
    switch (view) {
      case 'dashboard':
        return <Dashboard session={session} />;
      case 'my-attendance':
        return <MyAttendance session={session} />;
      case 'my-messages':
        return <MyMessages />;
      case 'profile':
        return <Profile />;
      case 'admin-attendance':
        return <AdminAttendance />;
      case 'admin-notice':
        return <AdminNotices />;
      case 'admin-template':
        return <AdminTemplates />;
      case 'admin-dept':
        return <AdminDepartments />;
      case 'admin-role':
        return <AdminRoles />;
      case 'admin-transfer':
        return <AdminTransfers />;
      case 'admin-user':
        return <AdminUsers />;
      default:
        return <Dashboard session={session} />;
    }
  };

  return (
    <>
      <AppLayout
        session={session}
        menus={menus}
        title={title}
        view={view}
        onNavigate={setView}
        onLogout={logout}
      >
        <ErrorBoundary>{renderView()}</ErrorBoundary>
      </AppLayout>

      <Modal
        title="请修改初始密码"
        open={!!session.mustChangePassword}
        closable={false}
        maskClosable={false}
        footer={null}
      >
        <p className="muted">首次登录必须修改初始密码后才能使用系统。</p>
        <Form form={passwordForm} layout="vertical" onFinish={changeInitialPassword}>
          <Form.Item name="oldPassword" label="原密码" rules={[{ required: true, message: '请输入原密码' }]}>
            <Input.Password />
          </Form.Item>
          <Form.Item name="newPassword" label="新密码" rules={[{ required: true, message: '请输入新密码' }]}>
            <Input.Password prefix={<LockOutlined />} placeholder="8-50 位，包含大写、小写和数字" />
          </Form.Item>
          <Form.Item name="confirmPassword" label="确认新密码" rules={[{ required: true, message: '请再次输入新密码' }]}>
            <Input.Password />
          </Form.Item>
          <Button type="primary" htmlType="submit" block data-testid="initial-password-submit">确认修改</Button>
        </Form>
      </Modal>
    </>
  );
}
