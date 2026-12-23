import { test, expect } from '@playwright/test'
import { setupMockApi, expectNoPageErrors } from './fixtures/mockApi.js'

test.describe('Arranger Catalog and Admin Manage Flows', () => {
  test('arranger catalog filters styles and voices and lets editors toggle favorites', async ({ page }) => {
    const assertNoErrors = expectNoPageErrors(page)
    const { requests } = await setupMockApi(page, { role: 'EDITOR' })

    await page.goto('/arrangers')
    await expect(page.getByRole('heading', { name: 'Arranger Catalog' })).toBeVisible()
    await expect(page.getByRole('heading', { name: 'Yamaha PSR-SX700' })).toBeVisible()
    await expect(page.getByText('OTS: 4')).toBeVisible()
    await expect(page.getByText('Sections: Main A, Main B, Main C, Main D')).toBeVisible()
    await expect(page.getByText('Parts: R1, R2, R3, Left')).toBeVisible()
    await expect(page.getByRole('heading', { name: 'PianoBallad' })).toBeVisible()
    await expect(page.getByRole('heading', { name: 'AcousticPop' })).toBeVisible()

    // Search styles
    const styleSearch = page.getByLabel('Search styles')
    await styleSearch.fill('AcousticPop')
    await expect(page.getByRole('heading', { name: 'AcousticPop' })).toBeVisible()
    await expect(page.getByRole('heading', { name: 'PianoBallad' })).toHaveCount(0)
    await styleSearch.fill('')

    // Favorites filter
    await page.getByRole('button', { name: '★ Favorites' }).click()
    await expect(page.getByRole('heading', { name: 'PianoBallad' })).toBeVisible()
    await expect(page.getByRole('heading', { name: 'AcousticPop' })).toHaveCount(0)
    await page.getByRole('button', { name: '★ Favorites' }).click()

    // Toggle favorite triggers PUT
    const favPromise = page.waitForResponse(
      r => r.request().method() === 'PUT' && new URL(r.url()).pathname === '/api/keyboards/100/styles/302/favorite'
    )
    await page.getByRole('button', { name: 'Add AcousticPop to favorites' }).click()
    const favRes = await favPromise
    expect(favRes.status()).toBe(200)
    expect(
      requests.some(
        r => r.method === 'PUT' && r.pathname === '/api/keyboards/100/styles/302/favorite'
      )
    ).toBe(true)

    // Switch to Voices tab and filter
    await page.getByRole('button', { name: 'Voices (2)' }).click()
    await expect(page.getByRole('heading', { name: 'ConcertGrand' })).toBeVisible()
    await expect(page.getByRole('heading', { name: 'WarmPad' })).toBeVisible()

    await page.getByLabel('Search voices').fill('WarmPad')
    await expect(page.getByRole('heading', { name: 'WarmPad' })).toBeVisible()
    await expect(page.getByRole('heading', { name: 'ConcertGrand' })).toHaveCount(0)

    assertNoErrors()
  })

  test('admin manage page handles allowed users, tags, arrangers, and AI assistant tabs', async ({ page }) => {
    const assertNoErrors = expectNoPageErrors(page)
    const { requests } = await setupMockApi(page, { role: 'ADMIN' })

    await page.goto('/manage')
    await expect(page.getByRole('heading', { name: 'Manage', exact: true })).toBeVisible()

    // Allowed Users tab
    await expect(page.getByText('admin@example.com', { exact: true })).toBeVisible()
    await expect(page.getByText('editor@example.com', { exact: true })).toBeVisible()

    await page.getByPlaceholder('musician@gmail.com').fill('new@example.com')
    await page.getByPlaceholder('e.g. Guitarist, Worship Lead').fill('Drummer')
    await page.getByRole('button', { name: 'Add Editor' }).click()
    await expect(page.getByText('Editor added to allowlist.')).toBeVisible()
    await expect(page.getByText('new@example.com')).toBeVisible()
    expect(
      requests.some(r => r.method === 'POST' && r.pathname === '/api/admin/allowed-users')
    ).toBe(true)

    // Remove editor via ConfirmDialog
    const editorRow = page.locator('div').filter({ hasText: 'editor@example.com' }).filter({
      has: page.getByRole('button', { name: 'Remove' }),
    }).last()
    await editorRow.getByRole('button', { name: 'Remove' }).click()
    const confirmDialog = page.getByRole('dialog')
    await expect(confirmDialog.getByRole('heading', { name: 'Remove Editor Access' })).toBeVisible()
    await confirmDialog.getByRole('button', { name: 'Remove' }).click()
    await expect(page.getByText('Removed "editor@example.com" from allowlist.')).toBeVisible()
    expect(
      requests.some(r => r.method === 'DELETE' && r.pathname === '/api/admin/allowed-users')
    ).toBe(true)

    // Tag Management tab: rename tag
    await page.getByRole('button', { name: 'Tag Management' }).click()
    await expect(page.getByRole('heading', { name: 'Tag Management' })).toBeVisible()
    const hymnRow = page.locator('div').filter({ hasText: 'Hymn' }).filter({
      has: page.getByRole('button', { name: 'Edit' }),
    }).last()
    await hymnRow.getByRole('button', { name: 'Edit' }).click()
    const editInput = page.locator('input[type="text"]').nth(1)
    await editInput.fill('Classic Hymn')
    await page.getByRole('button', { name: 'Save', exact: true }).click()
    await expect(page.getByText(/Updated "Hymn" → "Classic Hymn"/)).toBeVisible()
    expect(
      requests.some(r => r.method === 'PUT' && r.pathname === '/api/admin/tags/rename')
    ).toBe(true)

    // Arranger Catalog tab renders cleanly and edits keyboard capabilities
    await page.getByRole('button', { name: 'Arranger Catalog' }).click()
    await expect(page.getByText('PianoBallad').first()).toBeVisible()
    await page.getByRole('button', { name: 'Edit Keyboard' }).click()
    const kbDialog = page.getByRole('dialog')
    await expect(kbDialog.getByRole('heading', { name: 'Edit Keyboard' })).toBeVisible()
    await kbDialog.getByLabel('OTS Slots Count').selectOption('1')
    await kbDialog.getByRole('button', { name: 'Main C', exact: true }).click()
    await kbDialog.getByRole('button', { name: 'Main D', exact: true }).click()
    const kbUpdatePromise = page.waitForResponse(
      r => r.request().method() === 'PUT' && new URL(r.url()).pathname === '/api/admin/keyboards/100'
    )
    await kbDialog.getByRole('button', { name: 'Save', exact: true }).click()
    const kbUpdateRes = await kbUpdatePromise
    expect(kbUpdateRes.status()).toBe(200)
    await expect(page.getByText('OTS: 1')).toBeVisible()
    await expect(page.getByText('Sections: Main A, Main B')).toBeVisible()

    // AI Assistant tab renders cleanly
    await page.getByRole('button', { name: 'AI Assistant' }).click()
    await expect(page.getByRole('button', { name: 'Song Metadata' })).toBeVisible()

    // Backups / Export tab triggers both JSON downloads
    await page.getByRole('button', { name: 'Backups / Export' }).click()
    await expect(page.getByRole('heading', { name: 'Backups / JSON Export' })).toBeVisible()

    const songsDownloadPromise = page.waitForEvent('download')
    await page.getByRole('button', { name: 'Export All Songs (JSON)' }).click()
    const songsDownload = await songsDownloadPromise
    expect(songsDownload.suggestedFilename()).toMatch(/^songs-export-\d{4}-\d{2}-\d{2}\.json$/)
    expect(
      requests.some(r => r.method === 'GET' && r.pathname === '/api/admin/export/songs')
    ).toBe(true)

    const setListsDownloadPromise = page.waitForEvent('download')
    await page.getByRole('button', { name: 'Export All Set Lists (JSON)' }).click()
    const setListsDownload = await setListsDownloadPromise
    expect(setListsDownload.suggestedFilename()).toMatch(/^setlists-export-\d{4}-\d{2}-\d{2}\.json$/)
    expect(
      requests.some(r => r.method === 'GET' && r.pathname === '/api/admin/export/setlists')
    ).toBe(true)

    assertNoErrors()
  })
})
