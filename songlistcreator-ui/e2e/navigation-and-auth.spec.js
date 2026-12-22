import { test, expect } from '@playwright/test'
import { setupMockApi, expectNoPageErrors } from './fixtures/mockApi.js'

test.describe('Navigation, Auth, and Route Guards', () => {
  test('guest navbar hides New Song and shows expected navigation links', async ({ page }) => {
    const assertNoErrors = expectNoPageErrors(page)
    await setupMockApi(page, { role: 'ANONYMOUS' })

    await page.goto('/')

    const nav = page.locator('nav')
    await expect(nav.getByText('Guest')).toBeVisible()
    await expect(nav.getByRole('button', { name: 'Sign In' })).toBeVisible()
    await expect(nav.getByRole('link', { name: 'Songs', exact: true })).toBeVisible()
    await expect(nav.getByRole('link', { name: 'Set Lists', exact: true })).toBeVisible()
    await expect(nav.getByRole('link', { name: 'Arrangers', exact: true })).toBeVisible()
    await expect(nav.getByRole('link', { name: 'New Song' })).toHaveCount(0)

    assertNoErrors()
  })

  test('sign in modal opens, closes with Escape/button, and supports dev login/logout', async ({ page }) => {
    const assertNoErrors = expectNoPageErrors(page)
    await setupMockApi(page, { role: 'ANONYMOUS', devMode: true })

    await page.goto('/')

    // Open and close with Escape
    await page.locator('nav').getByRole('button', { name: 'Sign In' }).click()
    const dialog = page.getByRole('dialog')
    await expect(dialog).toBeVisible()
    await expect(dialog.getByRole('heading', { name: 'Sign In' })).toBeVisible()
    await page.keyboard.press('Escape')
    await expect(dialog).toHaveCount(0)

    // Open and close with close button
    await page.locator('nav').getByRole('button', { name: 'Sign In' }).click()
    await expect(dialog).toBeVisible()
    await dialog.getByRole('button', { name: 'Close sign in dialog' }).click()
    await expect(dialog).toHaveCount(0)

    // Open and sign in as Editor
    await page.locator('nav').getByRole('button', { name: 'Sign In' }).click()
    await dialog.getByRole('button', { name: 'Sign in as Editor' }).click()
    await expect(dialog).toHaveCount(0)

    const nav = page.locator('nav')
    await expect(nav.getByText('Editor', { exact: true }).first()).toBeVisible()
    await expect(nav.getByRole('button', { name: 'Sign Out' })).toBeVisible()
    await expect(nav.getByRole('link', { name: 'New Song' })).toBeVisible()

    // Sign out returns to Guest
    await nav.getByRole('button', { name: 'Sign Out' }).click()
    await expect(nav.getByText('Guest').first()).toBeVisible()
    await expect(nav.getByRole('button', { name: 'Sign In' })).toBeVisible()
    await expect(nav.getByRole('link', { name: 'New Song' })).toHaveCount(0)

    assertNoErrors()
  })

  test('route guards restrict editor/admin routes and show 404 for unknown paths', async ({ page }) => {
    const assertNoErrors = expectNoPageErrors(page)
    await setupMockApi(page, { role: 'ANONYMOUS' })

    for (const path of ['/new', '/edit/1', '/setlists/10/edit']) {
      await page.goto(path)
      await expect(page.getByRole('heading', { name: 'Editor Access Required' })).toBeVisible()
    }

    await page.goto('/manage')
    await expect(page.getByRole('heading', { name: 'Access Denied' })).toBeVisible()

    await page.goto('/unknown-route')
    await expect(page.getByRole('heading', { name: 'Page Not Found' })).toBeVisible()

    assertNoErrors()
  })

  test('editor cannot access admin manage route', async ({ page }) => {
    const assertNoErrors = expectNoPageErrors(page)
    await setupMockApi(page, { role: 'EDITOR' })

    await page.goto('/manage')
    await expect(page.getByRole('heading', { name: 'Access Denied' })).toBeVisible()

    assertNoErrors()
  })

  test('mobile hamburger menu toggles navigation links and aria-expanded', async ({ page }) => {
    const assertNoErrors = expectNoPageErrors(page)
    await page.setViewportSize({ width: 390, height: 844 })
    await setupMockApi(page, { role: 'EDITOR' })

    await page.goto('/')

    const toggle = page.getByRole('button', { name: 'Toggle menu' })
    await expect(toggle).toHaveAttribute('aria-expanded', 'false')

    await toggle.click()
    await expect(toggle).toHaveAttribute('aria-expanded', 'true')

    const nav = page.locator('nav')
    await expect(nav.getByRole('link', { name: 'Songs', exact: true })).toBeVisible()
    await expect(nav.getByRole('link', { name: 'Set Lists', exact: true })).toBeVisible()
    await expect(nav.getByRole('link', { name: 'Arrangers', exact: true })).toBeVisible()
    await expect(nav.getByRole('link', { name: 'New Song' })).toBeVisible()

    await nav.getByRole('link', { name: 'Set Lists', exact: true }).click()
    await expect(page).toHaveURL(/\/setlists$/)
    await expect(toggle).toHaveAttribute('aria-expanded', 'false')

    assertNoErrors()
  })
})
