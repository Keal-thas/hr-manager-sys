import { expect, test } from '@playwright/test';

test.use({
  viewport: { width: 390, height: 844 },
  video: {
    mode: process.env.E2E_VIDEO || 'on',
    size: { width: 720, height: 1280 },
    fps: 30
  }
});

test.describe('员工手机 H5', () => {
  test('员工可以在外部手机页登录并查看考勤明细', async ({ page }) => {
    await page.goto('/external/mobile.html');
    await expect(page.getByTestId('m-employee-no')).toBeVisible();
    await page.getByTestId('m-employee-no').fill('10004');
    await page.getByTestId('m-password').fill('Emp123456');
    await page.getByTestId('m-login-submit').click();

    await expect(page.getByTestId('m-list')).toBeVisible();
    await expect(page.getByText('李四').first()).toBeVisible();
    await page.locator('[data-testid^="m-item-"]').first().click();
    await expect(page.getByTestId('m-detail')).toBeVisible();
    await expect(page.getByText('考勤').first()).toBeVisible();
  });
});
