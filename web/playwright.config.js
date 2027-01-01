import { defineConfig, devices } from '@playwright/test';

const baseURL = process.env.E2E_BASE_URL || 'http://127.0.0.1:18080';
export default defineConfig({
  testDir: './e2e',
  timeout: 45000,
  expect: { timeout: 10000 },
  fullyParallel: false,
  workers: 1,
  retries: process.env.CI ? 2 : 0,
  reporter: [
    ['list'],
    ['html', { outputFolder: 'playwright-report', open: 'never' }]
  ],
  use: {
    baseURL,
    // 后端和业务统一按北京时间; 避免 CI/容器在 UTC 跨日或跨年时前端用错日期
    timezoneId: 'Asia/Shanghai',
    trace: 'retain-on-failure',
    screenshot: 'only-on-failure',
    video: {
      mode: process.env.E2E_VIDEO || 'on',
      // 默认不指定 size 会被缩到 800x800 以内, 1280x720 和桌面视口一致, 文字更清楚
      size: { width: 1280, height: 720 },
      fps: 30
    },
    launchOptions: {
      // 放慢每个操作, 录出来的视频更容易看; 传 E2E_SLOWMO=0 可关闭
      slowMo: Number(process.env.E2E_SLOWMO || 300)
    }
  },
  projects: [
    {
      name: 'chromium',
      use: { ...devices['Desktop Chrome'] }
    }
  ],
  webServer: process.env.E2E_BASE_URL ? undefined : {
    command: 'bash ../scripts/test/e2e-server.sh',
    url: `${baseURL}/api/health`,
    reuseExistingServer: !process.env.CI,
    timeout: 240000,
    stdout: 'pipe',
    stderr: 'pipe'
  }
});
