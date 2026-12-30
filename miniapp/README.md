# 企业微信小程序 (员工自助, 备选原型)

> 当前推荐用 H5 手机页 `web/mobile.html`, 技术栈和管理端一致, 见 [docs/FRONTEND.md](../docs/FRONTEND.md). 这里保留小程序版本, 等业务确认一定要小程序再继续.

员工在企业微信里打开, 自动登录, 查看自己的考勤并手写签字确认. 只有三个页面:

| 页面 | 作用 |
|---|---|
| `pages/index` | 打开即自动登录, 列出各月考勤和确认状态 |
| `pages/detail` | 某月考勤明细, 未确认时可去签字 |
| `pages/sign` | 手写签名 + 勾选同意 + 提交 |

## 怎么登录

```text
wx.qy.login -> code
POST /api/external/auth/wecom-login {code}   (oauth 默认 false, 即小程序 code)
  后端调企微 jscode2session 换成员 UserID
  按 sys_user.wecom_user_id 找员工, 没有时按工号 (use-employee-no-fallback)
  建立会话
```

小程序没有浏览器 Cookie, `utils/api.js` 把登录返回的会话 Cookie 存起来, 之后每次请求带上; 过期 (401) 时自动重新登录一次.

后端要启用并配置企业微信 (`HRMS_WECOM_*`, 见 [docs/WECOM.md](../docs/WECOM.md)).
初始密码未修改的账号, 后端会拒绝业务接口 (提示先改密码), 需要先在网页端改.

## 先看页面 (不连后端)

`utils/config.js` 里 `mock: true` 时用 `utils/mock.js` 的假数据, 不请求后端.

1. 用企业微信版微信开发者工具打开本目录 (`miniapp/`)
2. appid 先用测试号; 没有企业时可以用官方测试企业, 见 [开发者工具文档](https://developers.weixin.qq.com/miniprogram/dev/devtools/qywx-dev.html)
3. 编译即可看到三个页面

## 联调后端

1. `mock` 改成 `false`, `baseUrl` 改成后端地址 (小程序要求 HTTPS 域名, 并加入企业微信后台的服务器域名白名单)
2. 后端配好企业微信, 并给员工填企业微信 UserID (或让 UserID 等于工号)

## 未做

- 真机发布, 体验版, 企业微信工作台入口配置
- 通知消息, 站内信
- 小程序到内网后端的网络可达性 (手机访问内网地址) 是待定的部署问题
