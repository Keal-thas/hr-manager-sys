const api = require('../../utils/api')
const { statusText, rows, time } = require('../../utils/format')

Page({
  data: { loading: true, error: '', batchId: null, record: null, rows: [], signTime: '' },

  onLoad(query) {
    this.setData({ batchId: query.batchId })
  },

  // 从签字页返回时也要刷新状态
  onShow() {
    this.load()
  },

  load() {
    const batchId = this.data.batchId
    Promise.all([
      api.get('/api/external/my/attendance/detail?batchId=' + batchId),
      api.get('/api/external/attendance/columns')
    ])
      .then((res) => {
        const record = res[0]
        this.setData({
          loading: false,
          error: '',
          record: Object.assign({ statusText: statusText(record.status) }, record),
          rows: rows(res[1].attendance, record.data),
          signTime: time(record.signatureTime)
        })
        wx.setNavigationBarTitle({ title: record.batchYear + '年' + record.batchMonth + '月考勤' })
      })
      .catch((error) => this.setData({ loading: false, error: error.message }))
  },

  sign() {
    wx.navigateTo({ url: '/pages/sign/sign?batchId=' + this.data.batchId })
  }
})
