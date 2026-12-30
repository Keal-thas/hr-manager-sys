import React, { useEffect, useState } from 'react';
import api from './api';

// 打开即登录: 已有会话直接进; 企业微信带着 code 跳回来就换会话; 否则跳去企微授权.
// 默认企业微信登录失败直接失败; 后端开关打开时才显示工号密码登录 (测试或应急).
export default function Entry({ onLogin }) {
  const [state, setState] = useState('loading');
  const [error, setError] = useState('');
  const [wecomUrl, setWecomUrl] = useState('');
  const [form, setForm] = useState({ employeeNo: '', password: '' });

  useEffect(() => {
    start();
  }, []);

  const start = async () => {
    setState('loading');
    try {
      onLogin(await api.get('/external/auth/me'));
      return;
    } catch (e) {
      // 未登录, 继续
    }
    let passwordLoginEnabled = false;
    try {
      const options = await api.get('/external/auth/login-options');
      passwordLoginEnabled = Boolean(options?.passwordLoginEnabled);
    } catch (e) {
      // 读不到选项时按关闭处理
    }
    const params = new URLSearchParams(window.location.search);
    const code = params.get('code');
    const here = window.location.origin + window.location.pathname;
    try {
      if (code) {
        try {
          const data = await api.post('/external/auth/wecom-login', { code, oauth: true });
          window.history.replaceState(null, '', window.location.pathname);
          onLogin(data);
          return;
        } catch (e) {
          window.history.replaceState(null, '', window.location.pathname);
          if (!passwordLoginEnabled) {
            setError(e.message || '企业微信登录失败');
            setState('error');
            return;
          }
          setError(e.message || '企业微信登录失败');
        }
      }
      const url = await api.get('/external/auth/wecom-entry', { params: { redirectUri: here } });
      if (passwordLoginEnabled) {
        setWecomUrl(url || '');
        setState('password');
        return;
      }
      if (url) {
        window.location.replace(url);
        return;
      }
      setError('企业微信未启用, 无法登录');
      setState('error');
    } catch (e) {
      setError(e.message);
      setState('error');
    }
  };

  const submit = async (event) => {
    event.preventDefault();
    setError('');
    try {
      onLogin(await api.post('/external/auth/password-login', form));
    } catch (e) {
      // 错误提示已由接口封装弹出
    }
  };

  if (state === 'error') {
    return (
      <div className="m-notice">
        <div>{error}</div>
        <button className="m-btn m-btn-plain" onClick={() => { window.location.replace(window.location.pathname); }}>重试</button>
      </div>
    );
  }
  if (state === 'password') {
    return (
      <form className="m-login" onSubmit={submit}>
        <h1>我的考勤</h1>
        {error ? <div className="m-error">{error}</div> : null}
        {wecomUrl ? (
          <button className="m-btn" type="button" onClick={() => window.location.replace(wecomUrl)}>企业微信登录</button>
        ) : null}
        <p className="m-muted">工号密码登录 (测试或应急开启)</p>
        <input placeholder="工号" value={form.employeeNo} data-testid="m-employee-no"
          onChange={(e) => setForm({ ...form, employeeNo: e.target.value })} />
        <input placeholder="密码" type="password" value={form.password} data-testid="m-password"
          onChange={(e) => setForm({ ...form, password: e.target.value })} />
        <button className="m-btn" type="submit" data-testid="m-login-submit">登录</button>
      </form>
    );
  }
  return <div className="m-notice">正在登录…</div>;
}
