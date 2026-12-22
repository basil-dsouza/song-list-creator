import { test, expect } from '@playwright/test'
import { setupMockApi, expectNoPageErrors } from './fixtures/mockApi.js'

test.describe('Styles, Theme, and Responsive Layout Invariants', () => {
  test('desktop theme, button gradient, navbar rounding, and sticky toolbar styles apply correctly', async ({ page }) => {
    const assertNoErrors = expectNoPageErrors(page)
    await page.setViewportSize({ width: 1280, height: 800 })
    await setupMockApi(page, { role: 'EDITOR' })

    await page.goto('/')

    const bodyStyles = await page.evaluate(() => {
      const s = getComputedStyle(document.body)
      return {
        backgroundColor: s.backgroundColor,
        backgroundImage: s.backgroundImage,
        color: s.color,
      }
    })
    expect(bodyStyles.backgroundImage).toContain('linear-gradient')
    expect(bodyStyles.color).not.toBe('rgb(0, 0, 0)')

    // Desktop nav.glass-panel uses sm:!rounded-xl -> non-zero radius, translucent bg, border
    const navStyles = await page.locator('nav.glass-panel').evaluate((el) => {
      const s = getComputedStyle(el)
      return {
        borderRadius: parseFloat(s.borderTopLeftRadius),
        backgroundColor: s.backgroundColor,
        borderTopWidth: parseFloat(s.borderTopWidth),
      }
    })
    expect(navStyles.borderRadius).toBeGreaterThanOrEqual(8)
    expect(navStyles.borderTopWidth).toBeGreaterThanOrEqual(1)
    expect(navStyles.backgroundColor).not.toBe('rgba(0, 0, 0, 0)')

    // Primary button gradient and dark text (#0a0f1a -> rgb(10, 15, 26))
    const btnStyles = await page.locator('.btn-primary').first().evaluate((el) => {
      const s = getComputedStyle(el)
      return {
        backgroundImage: s.backgroundImage,
        color: s.color,
      }
    })
    expect(btnStyles.backgroundImage).toContain('linear-gradient')
    expect(btnStyles.color).toBe('rgb(10, 15, 26)')

    // SongViewer sticky toolbar uses !bg-navy-900/80 and sm:!p-4 (16px)
    await page.goto('/song/1')
    const toolbar = page.locator('.glass-panel').filter({ hasText: 'Lyrics Only' })
    const toolbarStyles = await toolbar.evaluate((el) => {
      const s = getComputedStyle(el)
      return {
        paddingTop: s.paddingTop,
        backgroundColor: s.backgroundColor,
        position: s.position,
      }
    })
    expect(toolbarStyles.paddingTop).toBe('16px')
    expect(toolbarStyles.position).toBe('sticky')
    expect(toolbarStyles.backgroundColor).not.toBe('rgba(255, 255, 255, 0.05)')

    // Sign In modal overlay is fixed and covers the viewport
    await page.locator('nav').getByRole('button', { name: 'Sign Out' }).click()
    await page.locator('nav').getByRole('button', { name: 'Sign In' }).click()
    const dialog = page.getByRole('dialog')
    await expect(dialog).toBeVisible()
    const overlayStyles = await dialog.evaluate((el) => {
      const overlay = el.parentElement
      const s = getComputedStyle(overlay)
      const rect = overlay.getBoundingClientRect()
      return {
        position: s.position,
        width: rect.width,
        height: rect.height,
        innerWidth: window.innerWidth,
        innerHeight: window.innerHeight,
      }
    })
    expect(overlayStyles.position).toBe('fixed')
    expect(overlayStyles.width).toBeGreaterThanOrEqual(overlayStyles.innerWidth)
    expect(overlayStyles.height).toBeGreaterThanOrEqual(overlayStyles.innerHeight)

    assertNoErrors()
  })

  test('mobile viewport has zero nav border-radius and no horizontal overflow across routes', async ({ page }) => {
    const assertNoErrors = expectNoPageErrors(page)
    await page.setViewportSize({ width: 390, height: 844 })
    await setupMockApi(page, { role: 'ADMIN' })

    const routes = ['/', '/song/1', '/setlists', '/arrangers', '/manage']
    for (const route of routes) {
      await page.goto(route)
      // Wait for main content to finish loading
      await page.waitForLoadState('networkidle')

      if (route === '/') {
        const radius = await page.locator('nav.glass-panel').evaluate(
          (el) => getComputedStyle(el).borderTopLeftRadius
        )
        expect(radius).toBe('0px')
      }

      const overflow = await page.evaluate(() => ({
        scrollWidth: document.documentElement.scrollWidth,
        innerWidth: window.innerWidth,
      }))
      expect(overflow.scrollWidth, `Horizontal overflow on ${route}`).toBeLessThanOrEqual(overflow.innerWidth)
    }

    assertNoErrors()
  })
})
