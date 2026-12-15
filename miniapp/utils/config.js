module.exports = {
  // true: 不连后端, 用 utils/mock.js 的假数据, 方便先看页面; 联调时改成 false
  mock: true,
  // 后端地址. 小程序要求 HTTPS 域名, 并加入企业微信后台的服务器域名白名单
  baseUrl: 'https://hr.example.com'
}
