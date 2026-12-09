import { expect, test, type Page } from '@playwright/test'

const player = { id: 1, email: 'p@example.com', name: 'Pat Player', roles: ['PLAYER'] }
const admin = { id: 2, email: 'a@example.com', name: 'Ada Admin', roles: ['PLAYER', 'ADMIN'] }

async function mockSession(page: Page, me: typeof player | null) {
  let current = me
  await page.route('**/api/health', (route) => route.fulfill({ json: { status: 'UP', time: '2026-01-01T00:00:00Z' } }))
  await page.route('**/api/me', (route) =>
    route.fulfill(current ? { json: current } : { status: 401, json: { status: 401 } }),
  )
  await page.route('**/api/auth/logout', (route) => {
    current = null
    return route.fulfill({ status: 204 })
  })
}

test('signed-out visitor sees Log in and is sent to login from a protected page', async ({ page }) => {
  await mockSession(page, null)
  await page.goto('/')
  await expect(page.getByRole('link', { name: 'Log in' })).toBeVisible()

  await page.goto('/account')
  await expect(page).toHaveURL(/\/login\?returnTo=%2Faccount/)
  await expect(page.getByRole('link', { name: 'Continue with Google' })).toHaveAttribute(
    'href',
    '/oauth2/authorization/google',
  )
})

test('banned accounts see an explanation on the login page', async ({ page }) => {
  await mockSession(page, null)
  await page.goto('/login?error=banned')
  await expect(page.getByRole('alert')).toContainText('banned')
})

test('a player sees their account but not the admin page', async ({ page }) => {
  await mockSession(page, player)
  await page.goto('/account')
  await expect(page.getByRole('heading', { name: 'Account' })).toBeVisible()
  await expect(page.getByText('p@example.com')).toBeVisible()
  await expect(page.getByRole('link', { name: 'Admin', exact: true })).toHaveCount(0)

  await page.goto('/admin')
  await expect(page.getByRole('heading', { name: 'Not authorized' })).toBeVisible()
})

test('an admin can open the admin page', async ({ page }) => {
  await mockSession(page, admin)
  await page.goto('/')
  await page.getByRole('link', { name: 'Admin', exact: true }).click()
  await expect(page.getByRole('heading', { name: 'Admin' })).toBeVisible()
})

test('logging out returns to the signed-out state', async ({ page }) => {
  await mockSession(page, player)
  await page.goto('/')
  await page.getByRole('button', { name: 'Log out' }).click()
  await expect(page.getByRole('link', { name: 'Log in' })).toBeVisible()
})
