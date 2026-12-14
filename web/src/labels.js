// 接口返回的编码值与界面文字, 时间显示格式
export const formatTime = (value) => (value ? String(value).replace('T', ' ').slice(0, 19) : '-');

const entry = (text, color = 'default') => ({ text, color });

export const attendanceStatus = {
  UNREAD: entry('未阅读'),
  READ: entry('已阅读', 'blue'),
  CONFIRMED: entry('已确认', 'green')
};

export const batchStatus = { PUBLISHED: entry('已发布', 'green') };

export const noticeStatus = { PUBLISHED: entry('已发布', 'green') };

export const templateStatus = { ACTIVE: entry('有效', 'green'), DISABLED: entry('失效') };

export const accountStatus = { ACTIVE: entry('启用', 'green'), DISABLED: entry('停用', 'red') };

export const noticeTarget = { ALL: entry('全员', 'blue'), DEPT: entry('部门', 'blue'), USER: entry('指定员工', 'blue') };

export const messageType = {
  ATTENDANCE: entry('考勤通知', 'blue'),
  ATTENDANCE_REMIND: entry('考勤提醒', 'orange'),
  ATTENDANCE_ABNORMAL: entry('考勤异常', 'red'),
  NOTICE: entry('系统通知', 'green')
};

export const transferAction = { IMPORT: entry('导入'), EXPORT: entry('导出'), DOWNLOAD: entry('下载原文件') };

export const transferBizType = {
  ATTENDANCE: entry('考勤清单'),
  PENALTY: entry('考勤异常清单'),
  OFFLINE_SIGNATURE: entry('线下签字'),
  NOTICE_RECIPIENT: entry('通知名单')
};

// 映射表转成 Select 选项
export const toOptions = (map) => Object.entries(map).map(([value, item]) => ({ value, label: item.text }));

export const monthOptions = Array.from({ length: 12 }, (_, i) => ({ value: i + 1, label: `${i + 1} 月` }));

// 与后端 UserService.DEFAULT_PASSWORD 一致
export const DEFAULT_PASSWORD = 'bydpcic@123';
