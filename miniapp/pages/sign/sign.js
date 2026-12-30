const api = require('../../utils/api')

Page({
  data: { batchId: null, agreed: false, hasInk: false, saving: false },

  onLoad(query) {
    this.setData({ batchId: query.batchId })
  },

  onReady() {
    wx.createSelectorQuery()
      .select('#pad')
      .fields({ node: true, size: true })
      .exec((res) => {
        const canvas = res[0].node
        const ratio = wx.getSystemInfoSync().pixelRatio
        canvas.width = res[0].width * ratio
        canvas.height = res[0].height * ratio
        const ctx = canvas.getContext('2d')
        ctx.scale(ratio, ratio)
        ctx.lineWidth = 3
        ctx.lineCap = 'round'
        ctx.lineJoin = 'round'
        ctx.strokeStyle = '#000'
        this.canvas = canvas
        this.ctx = ctx
        this.size = { width: res[0].width, height: res[0].height }
      })
  },

  start(e) {
    const p = e.touches[0]
    this.ctx.beginPath()
    this.ctx.moveTo(p.x, p.y)
  },

  move(e) {
    const p = e.touches[0]
    this.ctx.lineTo(p.x, p.y)
    this.ctx.stroke()
    if (!this.data.hasInk) {
      this.setData({ hasInk: true })
    }
  },

  clear() {
    this.ctx.clearRect(0, 0, this.size.width, this.size.height)
    this.setData({ hasInk: false })
  },

  toggleAgree() {
    this.setData({ agreed: !this.data.agreed })
  },

  submit() {
    if (!this.data.agreed) {
      wx.showToast({ title: '请先勾选同意', icon: 'none' })
      return
    }
    if (!this.data.hasInk) {
      wx.showToast({ title: '请先签名', icon: 'none' })
      return
    }
    this.setData({ saving: true })
    api.post('/api/external/my/attendance/confirm?batchId=' + this.data.batchId, {
      signatureImage: this.canvas.toDataURL('image/png'),
      agree: true
    })
      .then(() => {
        wx.showToast({ title: '已确认', icon: 'success' })
        setTimeout(() => wx.navigateBack(), 800)
      })
      .catch((error) => {
        this.setData({ saving: false })
        wx.showToast({ title: error.message, icon: 'none' })
      })
  }
})
