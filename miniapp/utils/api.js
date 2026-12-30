// 请求后端. 小程序没有浏览器 Cookie, 登录返回的会话 Cookie 自己存下来, 之后每次带上.
const config = require('./config')
const mock = require('./mock')

const COOKIE_KEY = 'session-cookie'
let loggingIn = null

function saveCookie(header) {
  const value = Array.isArray(header) ? header[0] : header
  const pair = String(value).split(';')[0]
  if (pair.indexOf('=') > 0) {
    wx.setStorageSync(COOKIE_KEY, pair)
  }
}

function send(method, path, data) {
  if (config.mock) {
    return mock.handle(method, path, data)
  }
  return new Promise((resolve, reject) => {
    const cookie = wx.getStorageSync(COOKIE_KEY)
    wx.request({
      url: config.baseUrl + path,
      method,
      data,
      header: cookie ? { Cookie: cookie } : {},
      success(res) {
        const setCookie = res.header['Set-Cookie'] || res.header['set-cookie']
        if (setCookie) {
          saveCookie(setCookie)
        }
        const body = res.data || {}
        if (body.code === 0) {
          resolve(body.data)
          return
        }
        const error = new Error(body.message || '请求失败')
        error.status = res.statusCode
        reject(error)
      },
      fail() {
        reject(new Error('网络不可用'))
      }
    })
  })
}

// 用企业微信身份登录. 同时发起多个请求时只登录一次.
function login() {
  if (!loggingIn) {
    loggingIn = new Promise((resolve, reject) => {
      if (config.mock) {
        resolve(mock.handle('POST', '/api/external/auth/wecom-login'))
        return
      }
      wx.qy.login({
        success: (res) => resolve(send('POST', '/api/external/auth/wecom-login', { code: res.code })),
        fail: () => reject(new Error('企业微信登录失败，请在企业微信中打开'))
      })
    }).then(
      (result) => { loggingIn = null; return result },
      (error) => { loggingIn = null; throw error }
    )
  }
  return loggingIn
}

// 会话过期 (401) 时自动重新登录一次再重试
function call(method, path, data) {
  return send(method, path, data).catch((error) => {
    if (error.status !== 401) {
      throw error
    }
    return login().then(() => send(method, path, data))
  })
}

module.exports = {
  login,
  get: (path, data) => call('GET', path, data),
  post: (path, data) => call('POST', path, data)
}
