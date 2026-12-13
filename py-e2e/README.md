# py-e2e (已标记删除, 仅供演示参考)

**不再维护.** 保留只是为了需要时看一看演示写法和录屏效果; 页面改动后这里不会跟着改, 也不参与 CI 和测试脚本, 跑不通属正常.

正式的 E2E 在 `web/e2e`, 新用例写在那里. 这里能做的事 (录屏, 轨迹, 放慢操作) JavaScript 版 Playwright 都支持.

用法 (指向一个已经运行的系统):

```bash
E2E_BASE_URL=http://<system-host>:18080 bash py-e2e/run.sh --record -k walkthrough
```
