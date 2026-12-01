// 接口返回的编码值与界面文字, 时间显示格式
export const formatTime = (value) => (value ? String(value).replace('T', ' ').slice(0, 19) : '-');

const entry = (text, color) => ({ text, color });

export const attendanceStatus = {
  UNREAD: entry('未阅读', 'default'),
  READ: entry('已阅读', 'blue'),
  CONFIRMED: entry('已确认', 'green')
};

export const batchStatus = { PUBLISHED: entry('已发布', 'green') };

export const noticeStatus = { PUBLISHED: entry('已发布', 'green') };

export const templateStatus = { ACTIVE: entry('有效', 'green'), DISABLED: entry('失效', 'default') };

export const accountStatus = { ACTIVE: entry('启用', 'green'), DISABLED: entry('停用', 'red') };

export const noticeTarget = { ALL: entry('全员', 'blue'), DEPT: entry('部门', 'blue'), USER: entry('指定员工', 'blue') };
