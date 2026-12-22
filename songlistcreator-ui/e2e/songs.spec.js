import { test, expect } from '@playwright/test'
import { setupMockApi, expectNoPageErrors } from './fixtures/mockApi.js'

test.describe('Songs List, Viewer, and Editor Flows', () => {
  test('filters songs by search query and multiple tags, then clears', async ({ page }) => {
    const assertNoErrors = expectNoPageErrors(page)
    await setupMockApi(page, { role: 'ANONYMOUS' })

    await page.goto('/')

    await expect(page.getByRole('heading', { name: 'Amazing Grace' })).toBeVisible()
    await expect(page.getByRole('heading', { name: 'Oceans' })).toBeVisible()
    await expect(page.getByRole('heading', { name: 'Joyful Joyful' })).toBeVisible()

    // Search by title
    const searchInput = page.getByPlaceholder('Search songs by title or tags...')
    await searchInput.fill('Oceans')
    await expect(page.getByRole('heading', { name: 'Oceans' })).toBeVisible()
    await expect(page.getByRole('heading', { name: 'Amazing Grace' })).toHaveCount(0)
    await searchInput.fill('')

    // Multi-tag AND filter
    await page.getByRole('button', { name: /Filter by Tags/ }).click()
    await page.getByRole('button', { name: /^Hymn\s+2$/ }).click()
    await expect(page.getByRole('heading', { name: 'Amazing Grace' })).toBeVisible()
    await expect(page.getByRole('heading', { name: 'Joyful Joyful' })).toBeVisible()
    await expect(page.getByRole('heading', { name: 'Oceans' })).toHaveCount(0)

    await page.getByRole('button', { name: /Filter by Tags \(1\)/ }).click()
    await page.getByRole('button', { name: /^Upbeat\s+1$/ }).click()
    await expect(page.getByRole('heading', { name: 'Joyful Joyful' })).toBeVisible()
    await expect(page.getByRole('heading', { name: 'Amazing Grace' })).toHaveCount(0)

    await page.getByRole('button', { name: 'Clear', exact: true }).click()
    await expect(page.getByRole('heading', { name: 'Amazing Grace' })).toBeVisible()
    await expect(page.getByRole('heading', { name: 'Oceans' })).toBeVisible()
    await expect(page.getByRole('heading', { name: 'Joyful Joyful' })).toBeVisible()

    assertNoErrors()
  })

  test('shows error alert on initial fetch failure and recovers on retry', async ({ page }) => {
    const assertNoErrors = expectNoPageErrors(page)
    const { clearFailRoute } = await setupMockApi(page, {
      role: 'ANONYMOUS',
      failRoutes: {
        'GET /api/songs': { status: 500, body: { error: 'Server error' } },
      },
    })

    await page.goto('/')

    const alert = page.getByRole('alert')
    await expect(alert).toContainText('Failed to load songs')
    clearFailRoute('GET /api/songs')
    await alert.getByRole('button', { name: 'Retry' }).click()

    await expect(page.getByRole('heading', { name: 'Amazing Grace' })).toBeVisible()
    await expect(page.getByRole('heading', { name: 'Oceans' })).toBeVisible()
    await expect(page.getByRole('heading', { name: 'Joyful Joyful' })).toBeVisible()

    assertNoErrors()
  })

  test('song viewer supports transpose, lyrics-only toggle, zoom, and hiding arranger', async ({ page }) => {
    const assertNoErrors = expectNoPageErrors(page)
    await setupMockApi(page, { role: 'ANONYMOUS' })

    await page.goto('/song/1')

    await expect(page.getByRole('heading', { name: 'Amazing Grace' })).toBeVisible()
    await expect(page.getByText('John Newton — Key: C')).toBeVisible()
    await expect(page.getByText('Time: 3/4')).toBeVisible()
    await expect(page.getByText('Tempo: 72 BPM')).toBeVisible()
    await expect(page.getByText('PSR-SX700', { exact: true })).toBeVisible()
    await expect(page.getByText('Ballad Piano')).toBeVisible()

    // Transpose +1
    await page.getByRole('button', { name: 'Transpose up one semitone' }).click()
    await expect(page.getByText('Transposed +1')).toBeVisible()
    await expect(page.getByText('John Newton — Key: C#')).toBeVisible()

    // Zoom A+ and reset
    await page.getByRole('button', { name: 'Increase text size' }).click()
    const resetZoom = page.getByRole('button', { name: 'Reset text size to 100%' })
    await expect(resetZoom).toHaveText('110%')
    await resetZoom.click()
    await expect(resetZoom).toHaveText('100%')

    // Lyrics Only toggle hides transpose controls
    const lyricsOnlyBtn = page.getByRole('button', { name: 'Lyrics Only' })
    await lyricsOnlyBtn.click()
    await expect(lyricsOnlyBtn).toHaveAttribute('aria-pressed', 'true')
    await expect(page.getByRole('button', { name: 'Transpose up one semitone' })).toHaveCount(0)

    // Hide arranger keyboard
    await page.getByLabel('Select arranger keyboard').selectOption('none')
    await expect(page.getByText('Ballad Piano')).toHaveCount(0)

    assertNoErrors()
  })

  test('editor can add song to set list and delete song with confirmation', async ({ page }) => {
    const assertNoErrors = expectNoPageErrors(page)
    const { requests } = await setupMockApi(page, { role: 'EDITOR' })

    await page.goto('/song/1')

    // Add to Set List modal
    await page.getByRole('button', { name: '+ Set List' }).click()
    const addDialog = page.getByRole('dialog')
    await expect(addDialog.getByRole('heading', { name: 'Add to Set List' })).toBeVisible()
    await addDialog.getByRole('button', { name: /Sunday Morning/ }).click()
    await expect(addDialog.getByText('Added to Sunday Morning!')).toBeVisible()
    await expect(addDialog).toHaveCount(0)

    expect(
      requests.some(r => r.method === 'POST' && r.pathname === '/api/setlists/10/songs/1')
    ).toBe(true)

    // Delete Song confirmation dialog
    await page.getByRole('button', { name: 'Delete', exact: true }).first().click()
    const confirmDialog = page.getByRole('dialog')
    await expect(confirmDialog.getByRole('heading', { name: 'Delete Song' })).toBeVisible()
    await confirmDialog.getByRole('button', { name: 'Delete', exact: true }).click()

    await expect(page).toHaveURL(/\/$/)
    expect(
      requests.some(r => r.method === 'DELETE' && r.pathname === '/api/songs/1')
    ).toBe(true)
    await expect(page.getByRole('heading', { name: 'Amazing Grace' })).toHaveCount(0)

    assertNoErrors()
  })

  test('editor can auto-format chords and create a new song', async ({ page }) => {
    const assertNoErrors = expectNoPageErrors(page)
    const { requests } = await setupMockApi(page, { role: 'EDITOR' })

    await page.goto('/new')

    await expect(page.getByRole('heading', { name: 'New Song' })).toBeVisible()
    await page.locator('input[name="title"]').fill('Test Anthem')
    await page.locator('input[name="artist"]').fill('Test Composer')
    const lyricsArea = page.locator('textarea[name="lyrics"]')
    await lyricsArea.fill('C      G\nHello world')

    await page.getByRole('button', { name: 'Auto-Format Chords' }).click()
    await expect(lyricsArea).toHaveValue('[C]Formatted [G]lyrics')
    expect(
      requests.some(r => r.method === 'POST' && r.pathname === '/api/songs/format')
    ).toBe(true)

    await page.getByRole('button', { name: 'Save Song' }).click()
    await expect(page).toHaveURL(/\/$/)
    expect(
      requests.some(r => r.method === 'POST' && r.pathname === '/api/songs')
    ).toBe(true)
    await expect(page.getByRole('heading', { name: 'Test Anthem' })).toBeVisible()

    assertNoErrors()
  })
})
