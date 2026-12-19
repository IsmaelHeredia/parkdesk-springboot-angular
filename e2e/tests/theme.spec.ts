import { expect, test } from '@playwright/test';

const DARK_BG = 'rgb(29, 32, 33)';
const LIGHT_BG = 'rgb(235, 219, 178)';

test.describe('con el sistema en modo oscuro', () => {
  test.use({ colorScheme: 'dark' });

  test('el botón alterna el tema y se recuerda al recargar', async ({ page }) => {
    await page.goto('/login');
    const html = page.locator('html');
    await expect(html).toHaveAttribute('data-theme', 'dark');
    await expect(page.locator('body')).toHaveCSS('background-color', DARK_BG);

    await page.getByRole('button', { name: 'Cambiar a tema claro' }).click();
    await expect(html).toHaveAttribute('data-theme', 'light');
    await expect(page.locator('body')).toHaveCSS('background-color', LIGHT_BG);

    await page.reload();
    await expect(html).toHaveAttribute('data-theme', 'light');
    await expect(page.getByRole('button', { name: 'Cambiar a tema oscuro' })).toBeVisible();
  });
});

test.describe('con el sistema en modo claro', () => {
  test.use({ colorScheme: 'light' });

  test('la primera visita respeta el tema del sistema', async ({ page }) => {
    await page.goto('/login');
    await expect(page.locator('html')).toHaveAttribute('data-theme', 'light');
    await expect(page.locator('body')).toHaveCSS('background-color', LIGHT_BG);
  });
});
