// 假数据, 只在 config.mock 为 true 时用, 形状和后端接口一致.
const columns = {
  attendance: [
    { key: '应出勤天数', title: '应出勤天数', code: null, group: null },
    { key: '实际出勤天数', title: '实际出勤天数', code: 'CQ', group: null },
    { key: '工作日缺勤天数', title: '工作日缺勤天数', code: 'D/Db', group: null },
    { key: '加班小时数', title: '加班小时数', code: 'H/Hb', group: null },
    { key: '本月年休天数', title: '本月年休天数', code: null, group: null },
    { key: '病假天数', title: '病假天数', code: 'BJ', group: null },
    { key: '迟到10分钟含以内', title: '迟到10分钟含以内', code: null, group: null },
    { key: '个人原因打卡/签到异常次数', title: '个人原因打卡/签到异常次数', code: null, group: null },
    { key: '说明', title: '说明', code: null, group: null }
  ],
  penalty: []
}

const user = { id: 1, employeeNo: '10001', name: '张三', departmentName: '生产一部' }

const records = [
  {
    id: 3, batchId: 3, batchYear: 2026, batchMonth: 11, employeeNo: '10001', name: '张三',
    departmentName: '生产一部', status: 'UNREAD', signatureTime: null, agree: null,
    data: { 应出勤天数: 22, 实际出勤天数: 20, 工作日缺勤天数: 0, 加班小时数: 6, 本月年休天数: 2, 病假天数: 0, '迟到10分钟含以内': 1, '个人原因打卡/签到异常次数': 1, 说明: '11月5日补打卡一次' },
    penalties: []
  },
  {
    id: 2, batchId: 2, batchYear: 2026, batchMonth: 10, employeeNo: '10001', name: '张三',
    departmentName: '生产一部', status: 'CONFIRMED', signatureTime: '2026-11-03T10:21:00', agree: true,
    data: { 应出勤天数: 21, 实际出勤天数: 21, 工作日缺勤天数: 0, 加班小时数: 12, 本月年休天数: 0, 病假天数: 0 },
    penalties: [], signatureImage: ''
  },
  {
    id: 1, batchId: 1, batchYear: 2026, batchMonth: 9, employeeNo: '10001', name: '张三',
    departmentName: '生产一部', status: 'CONFIRMED', signatureTime: '2026-10-08T09:02:00', agree: true,
    data: { 应出勤天数: 22, 实际出勤天数: 21, 工作日缺勤天数: 1, 加班小时数: 0, 本月年休天数: 0, 病假天数: 1 },
    penalties: [], signatureImage: ''
  }
]

function find(batchId) {
  return records.filter((r) => r.batchId === Number(batchId))[0]
}

function ok(data) {
  return new Promise((resolve) => setTimeout(() => resolve(JSON.parse(JSON.stringify(data))), 300))
}

function fail(message) {
  return new Promise((resolve, reject) => setTimeout(() => reject(new Error(message)), 300))
}

function handle(method, path, data) {
  const url = path.split('?')[0]
  const query = {}
  ;(path.split('?')[1] || '').split('&').forEach((pair) => {
    const kv = pair.split('=')
    if (kv[0]) {
      query[kv[0]] = decodeURIComponent(kv[1] || '')
    }
  })
  if (url === '/api/external/auth/wecom-login') {
    return ok({ user })
  }
  if (url === '/api/external/attendance/columns') {
    return ok(columns)
  }
  if (url === '/api/external/my/attendance/history') {
    return ok({ records, total: records.length, current: 1, size: 20 })
  }
  if (url === '/api/external/my/attendance/detail') {
    const record = find(query.batchId)
    if (record.status === 'UNREAD') {
      record.status = 'READ'
    }
    return ok(record)
  }
  if (url === '/api/external/my/attendance/confirm') {
    const record = find(query.batchId)
    if (!data || !data.agree) {
      return fail('请阅读并同意考勤内容')
    }
    record.status = 'CONFIRMED'
    record.agree = true
    record.signatureTime = new Date().toISOString().slice(0, 19)
    record.signatureImage = data.signatureImage
    return ok(record)
  }
  return fail('mock 没有这个接口: ' + path)
}

module.exports = { handle }
