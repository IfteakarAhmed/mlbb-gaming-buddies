import { expect, test } from '@playwright/test'

test.beforeEach(async ({ page }) => {
  await page.route('**/api/me', (route) => route.fulfill({ status: 401, json: { status: 401 } }))
})

test('shell renders and shows backend status', async ({ page }) => {
  await page.route('**/api/health', (route) =>
    route.fulfill({ json: { status: 'UP', time: '2026-01-01T00:00:00Z' } }),
  )
  await page.goto('/')
  await expect(page.getByRole('navigation', { name: 'Main' })).toBeVisible()
  await expect(page.getByRole('main')).toBeVisible()
  await expect(page.getByText('Backend: UP')).toBeVisible()
})

test('shows an error state when the backend is down', async ({ page }) => {
  await page.route('**/api/health', (route) => route.abort())
  await page.goto('/')
  await expect(page.getByRole('alert')).toBeVisible()
})

test('unknown route shows not found', async ({ page }) => {
  await page.route('**/api/health', (route) => route.abort())
  await page.goto('/nope')
  await expect(page.getByRole('heading', { name: 'Page not found' })).toBeVisible()
})
