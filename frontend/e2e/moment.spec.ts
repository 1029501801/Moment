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

function uniqueTitle(prefix: string): string {
  return `${prefix} ${Date.now()} ${Math.random().toString(36).slice(2, 8)}`
}

function shanghaiInput(date: Date): string {
  const parts = Object.fromEntries(
    new Intl.DateTimeFormat('en-CA', {
      timeZone: 'Asia/Shanghai',
      year: 'numeric',
      month: '2-digit',
      day: '2-digit',
      hour: '2-digit',
      minute: '2-digit',
      hourCycle: 'h23'
    })
      .formatToParts(date)
      .filter(part => part.type !== 'literal')
      .map(part => [part.type, part.value])
  )
  return `${parts.year}-${parts.month}-${parts.day}T${parts.hour}:${parts.minute}`
}

async function createTask(
  page: Page,
  title: string,
  options: { type?: 'normal' | 'roaming'; startsAt?: Date; endsAt?: Date } = {}
): Promise<void> {
  await page.getByRole('link', { name: '＋ 记录一件事' }).click()
  await page.getByLabel('任务名称').fill(title)
  if (options.type === 'roaming') {
    await page.getByRole('button', { name: '漫游任务' }).click()
  }
  if (options.startsAt && options.endsAt) {
    await page.getByLabel('开始').fill(shanghaiInput(options.startsAt))
    await page.getByLabel('结束').fill(shanghaiInput(options.endsAt))
  }
  await page.getByRole('button', { name: '保存任务' }).click()
  await expect(page).toHaveURL('/')
}

test('creates a task and finds it in task management', async ({ page }, testInfo) => {
  await login(page)
  await expectNoHorizontalOverflow(page)
  const title = uniqueTitle('浏览器验收')

  await createTask(page, title)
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

test('edits and completes a task from task management', async ({ page }) => {
  await login(page)
  const title = uniqueTitle('待编辑任务')
  const editedTitle = `${title} 已调整`
  await createTask(page, title)

  await page.goto('/tasks')
  const row = page.locator('.task-row').filter({ hasText: title })
  await row.getByRole('button', { name: '编辑' }).click()
  await page.getByLabel('任务名称').fill(editedTitle)
  await page.getByRole('button', { name: '保存任务' }).click()
  await expect(page).toHaveURL('/')

  await page.goto('/tasks')
  const editedRow = page.locator('.task-row').filter({ hasText: editedTitle })
  await expect(editedRow).toBeVisible()
  await editedRow.getByRole('button', { name: '完成' }).click()
  await page.getByRole('button', { name: '已完成' }).click()
  await expect(page.locator('.task-row').filter({ hasText: editedTitle })).toBeVisible()
})

test('archives and restores a pending task', async ({ page }) => {
  await login(page)
  const title = uniqueTitle('待归档任务')
  await createTask(page, title)

  await page.goto('/tasks')
  const pendingRow = page.locator('.task-row').filter({ hasText: title })
  await pendingRow.getByRole('button', { name: '归档' }).click()
  await expect(pendingRow).toBeHidden()

  await page.getByRole('button', { name: '已归档' }).click()
  const archivedRow = page.locator('.task-row').filter({ hasText: title })
  await expect(archivedRow).toBeVisible()
  await archivedRow.getByRole('button', { name: '恢复' }).click()
  await expect(archivedRow).toBeHidden()

  await page.getByRole('button', { name: '待完成' }).click()
  await expect(page.locator('.task-row').filter({ hasText: title })).toBeVisible()
})

test('locks an active schedule and confirms before roaming', async ({ page }) => {
  await login(page)
  const roamingTitle = uniqueTitle('漫游入口')
  const scheduledTitle = uniqueTitle('锁定计划')
  const now = new Date()

  await createTask(page, roamingTitle, { type: 'roaming' })
  await createTask(page, scheduledTitle, {
    startsAt: new Date(now.getTime() - 5 * 60_000),
    endsAt: new Date(now.getTime() + 20 * 60_000)
  })

  await expect(page.getByRole('heading', { name: scheduledTitle })).toBeVisible()
  await expect(page.getByText('当前计划')).toBeVisible()
  await page.getByRole('button', { name: /随机漫游/ }).click()
  await expect(page.getByRole('dialog')).toBeVisible()
  await page.getByRole('button', { name: '看一下漫游任务' }).click()
  await expect(page).toHaveURL('/roam')
  await expect(page.getByRole('heading', { name: roamingTitle })).toBeVisible()

  await page.getByRole('link', { name: '返回当前' }).click()
  await page.getByRole('button', { name: '完成' }).click()
  await expect(page.getByRole('heading', { name: scheduledTitle })).toBeHidden()
})

test('shows an overlap error for a conflicting execution block', async ({ page }) => {
  await login(page)
  const firstTitle = uniqueTitle('时段冲突一')
  const secondTitle = uniqueTitle('时段冲突二')
  const now = new Date()
  const startsAt = new Date(now.getTime() - 5 * 60_000)
  const endsAt = new Date(now.getTime() + 20 * 60_000)

  await createTask(page, firstTitle, { startsAt, endsAt })
  await page.getByRole('link', { name: '＋ 记录一件事' }).click()
  await page.getByLabel('任务名称').fill(secondTitle)
  await page.getByLabel('开始').fill(shanghaiInput(new Date(startsAt.getTime() + 60_000)))
  await page.getByLabel('结束').fill(shanghaiInput(new Date(endsAt.getTime() - 60_000)))
  await page.getByRole('button', { name: '保存任务' }).click()
  await expect(page.getByRole('alert')).toContainText('执行时段与已有任务重叠')

  await page.goto('/')
  await page.getByRole('button', { name: '完成' }).click()
  await expect(page.getByRole('heading', { name: firstTitle })).toBeHidden()
})
