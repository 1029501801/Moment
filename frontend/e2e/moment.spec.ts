import { expect, test, type Page } from '@playwright/test'

async function login(page: Page): Promise<void> {
  await page.goto('/login')
  await page.getByLabel('邮箱').fill('owner@moment.local')
  await page.getByLabel('密码').fill('local-browser-check')
  await page.getByRole('button', { name: '进入 Moment' }).click()
  await expect(page).toHaveURL('/')
}

async function expectNoHorizontalOverflow(page: Page): Promise<void> {
  const hasOverflow = await page.evaluate(
    () => document.documentElement.scrollWidth > document.documentElement.clientWidth
  )
  expect(hasOverflow).toBe(false)
}

test('creates a task and finds it in task management', async ({ page }, testInfo) => {
  await login(page)
  await expectNoHorizontalOverflow(page)
  const title = `浏览器验收 ${Date.now()}`

  await page.getByRole('link', { name: '＋ 记录一件事' }).click()
  await page.getByLabel('任务名称').fill(title)
  await page.getByRole('button', { name: '保存任务' }).click()

  await expect(page).toHaveURL('/')
  const taskManagementLink = testInfo.project.name === 'mobile' ? '任务' : '全部任务'
  await page.getByRole('link', { name: taskManagementLink }).click()
  await expect(page.getByRole('heading', { name: title })).toBeVisible()
  await expectNoHorizontalOverflow(page)
})

test('keeps the primary mobile navigation usable', async ({ page }, testInfo) => {
  test.skip(testInfo.project.name !== 'mobile', 'Mobile-only layout assertion')
  await login(page)

  const navigation = page.getByRole('navigation', { name: '主导航' })
  await expect(navigation).toBeVisible()
  await expect(navigation.getByRole('link', { name: '此刻' })).toBeVisible()
  await expect(navigation.getByRole('link', { name: '任务' })).toBeVisible()

  await page.getByRole('link', { name: '＋ 记录一件事' }).click()
  await expect(page.getByLabel('任务名称')).toBeFocused()
  await expectNoHorizontalOverflow(page)
})
