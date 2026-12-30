const api = require('../../utils/api')
const { statusText } = require('../../utils/format')

Page({
  data: { loading: true, error: '', name: '', department: '', items: [] },

  onShow() {
    this.load()
  },

  // 进入即自动登录 (企业微信身份), 不需要输入工号和密码
  load() {
    this.setData({ loading: true, error: '' })
    api.login()
      .then((result) => {
        const user = result.user
        this.setData({ name: user.name, department: user.departmentName })
        return api.get('/api/external/my/attendance/history?page=1&size=20')
      })
      .then((page) => {
        const items = page.records.map((r) => ({
          batchId: r.batchId,
          title: r.batchYear + '年' + r.batchMonth + '月',
          status: r.status,
          statusText: statusText(r.status),
          dueDays: r.data['应出勤天数'],
          actualDays: r.data['实际出勤天数']
        }))
        this.setData({ items, loading: false })
      })
      .catch((error) => this.setData({ loading: false, error: error.message }))
  },

  open(e) {
    wx.navigateTo({ url: '/pages/detail/detail?batchId=' + e.currentTarget.dataset.id })
  }
})
