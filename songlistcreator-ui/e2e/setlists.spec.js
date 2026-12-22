import { test, expect } from '@playwright/test'
import { setupMockApi, expectNoPageErrors } from './fixtures/mockApi.js'

test.describe('Set Lists Flows', () => {
  test('lists saved set lists and opens viewer with lyrics-only toggle', async ({ page }) => {
    const assertNoErrors = expectNoPageErrors(page)
    await setupMockApi(page, { role: 'ANONYMOUS' })

    await page.goto('/setlists')
    await expect(page.getByRole('heading', { name: 'Your Set Lists' })).toBeVisible()
    await expect(page.getByRole('heading', { name: 'Sunday Morning' })).toBeVisible()
    await expect(page.getByText('2 songs')).toBeVisible()

    await page.getByRole('link', { name: /Sunday Morning/ }).click()
    await expect(page).toHaveURL(/\/setlists\/10$/)

    await expect(page.getByText('#1', { exact: true })).toBeVisible()
    await expect(page.getByRole('heading', { name: 'Amazing Grace' })).toBeVisible()
    await expect(page.getByText('#2', { exact: true })).toBeVisible()
    await expect(page.getByRole('heading', { name: 'Oceans' })).toBeVisible()
    await expect(page.getByText('Transposed +2')).toBeVisible()
    await expect(page.getByText('Ballad Piano')).toBeVisible()
    await expect(page.getByText('Key: C')).toBeVisible()

    // Lyrics Only hides key labels and arranger summary
    const lyricsOnlyBtn = page.getByRole('button', { name: 'Lyrics Only' })
    await lyricsOnlyBtn.click()
    await expect(lyricsOnlyBtn).toHaveAttribute('aria-pressed', 'true')
    await expect(page.getByText('Key: C')).toHaveCount(0)
    await expect(page.getByText('Ballad Piano')).toHaveCount(0)

    assertNoErrors()
  })

  test('stateless URL set list viewer shows unsaved badge and editor can save to account', async ({ page }) => {
    const assertNoErrors = expectNoPageErrors(page)
    const { requests } = await setupMockApi(page, { role: 'EDITOR' })

    await page.goto('/setlists/view?name=Friday%20Jam&songs=1:2,2:0')

    await expect(page.getByRole('heading', { name: 'Friday Jam' })).toBeVisible()
    await expect(page.getByText('URL-only (Unsaved)')).toBeVisible()
    await expect(page.getByText('Transposed +2')).toBeVisible()
    await expect(page.getByRole('button', { name: 'Copy Link' })).toBeVisible()

    const saveBtn = page.getByRole('button', { name: 'Save to Account' })
    await expect(saveBtn).toBeVisible()
    await saveBtn.click()

    await expect(page.getByText('Saved to your Set Lists!')).toBeVisible()
    expect(
      requests.some(r => r.method === 'POST' && r.pathname === '/api/setlists')
    ).toBe(true)

    assertNoErrors()
  })

  test('guest can build a shareable URL set list', async ({ page }) => {
    const assertNoErrors = expectNoPageErrors(page)
    await setupMockApi(page, { role: 'ANONYMOUS' })

    await page.goto('/setlists/new')
    await expect(page.getByRole('heading', { name: 'Create Set List' })).toBeVisible()

    await page.getByPlaceholder('e.g. Sunday Morning Worship').fill('Acoustic Night')
    await page.getByRole('button', { name: /Amazing Grace/ }).click()
    await page.getByRole('button', { name: /Joyful Joyful/ }).click()
    await expect(page.getByText('2 songs selected')).toBeVisible()

    await page.getByRole('button', { name: 'View / Share as URL' }).click()
    await expect(page).toHaveURL(/\/setlists\/view\?name=Acoustic%20Night/)
    await expect(page.getByRole('heading', { name: 'Acoustic Night' })).toBeVisible()
    await expect(page.getByText('URL-only (Unsaved)')).toBeVisible()

    assertNoErrors()
  })

  test('editor can save a new set list to account', async ({ page }) => {
    const assertNoErrors = expectNoPageErrors(page)
    const { requests } = await setupMockApi(page, { role: 'EDITOR' })

    await page.goto('/setlists/new')
    await page.getByPlaceholder('e.g. Sunday Morning Worship').fill('Evening Service')
    await page.getByRole('button', { name: /Oceans/ }).click()
    await page.getByRole('button', { name: 'Save to Account' }).click()

    await expect(page).toHaveURL(/\/setlists$/)
    expect(
      requests.some(r => r.method === 'POST' && r.pathname === '/api/setlists')
    ).toBe(true)
    await expect(page.getByRole('heading', { name: 'Evening Service' })).toBeVisible()

    assertNoErrors()
  })
})
