import React, { useEffect, useState } from 'react';
import Entry from './Entry';
import AttendanceList from './AttendanceList';
import AttendanceDetail from './AttendanceDetail';
import SignPad from './SignPad';

// 企业微信里打开的手机页: 自动登录, 看考勤, 签字确认. 页面少, 用一个状态切换, 不引入路由.
export default function MobileApp() {
  const [session, setSession] = useState(null);
  const [page, setPage] = useState({ name: 'list' });

  useEffect(() => {
    const unauthorized = () => setSession(null);
    window.addEventListener('app:unauthorized', unauthorized);
    return () => window.removeEventListener('app:unauthorized', unauthorized);
  }, []);

  if (!session) {
    return <Entry onLogin={setSession} />;
  }
  if (session.mustChangePassword) {
    return <div className="m-notice">请先在电脑上登录系统，修改初始密码后再使用。</div>;
  }
  if (page.name === 'sign') {
    return <SignPad batchId={page.batchId} onDone={() => setPage({ name: 'detail', batchId: page.batchId })}
      onBack={() => setPage({ name: 'detail', batchId: page.batchId })} />;
  }
  if (page.name === 'detail') {
    return <AttendanceDetail batchId={page.batchId} 
      onBack={() => setPage({ name: 'list' })} onSign={() => setPage({ name: 'sign', batchId: page.batchId })} />;
  }
  return <AttendanceList user={session.user} onOpen={(batchId) => setPage({ name: 'detail', batchId })} />;
}
