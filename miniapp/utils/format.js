const STATUS_TEXT = { UNREAD: '未读', READ: '已读未确认', CONFIRMED: '已确认' }

function statusText(status) {
  return STATUS_TEXT[status] || status
}

// 数值 0 和空值不展示, 手机上只看有内容的项
function isBlank(value) {
  return value === null || value === undefined || value === '' || value === 0
}

// 按列定义的顺序把 data 变成 [{title, code, value}]
function rows(columns, data) {
  const result = []
  columns.forEach((column) => {
    const value = (data || {})[column.key]
    if (!isBlank(value)) {
      const title = column.group ? column.group + ' · ' + column.title : column.title
      result.push({ key: column.key, title, code: column.code, value })
    }
  })
  return result
}

function pad(n) {
  return n < 10 ? '0' + n : '' + n
}

function time(value) {
  if (!value) {
    return ''
  }
  const d = new Date(String(value).replace(/-/g, '/').replace('T', ' '))
  return d.getFullYear() + '-' + pad(d.getMonth() + 1) + '-' + pad(d.getDate()) +
    ' ' + pad(d.getHours()) + ':' + pad(d.getMinutes())
}

module.exports = { statusText, rows, time }
