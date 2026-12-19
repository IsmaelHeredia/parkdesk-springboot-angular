import { expect, test } from '../support/fixtures';

const screens = [
  { link: 'Panel', url: /\/panel$/, title: 'Panel · ParkDesk' },
  { link: 'Estacionamiento', url: /\/estacionamiento$/, title: 'Estacionamiento · ParkDesk' },
  { link: 'Reportes', url: /\/reportes$/, title: 'Reportes · ParkDesk' },
  { link: 'Tarifas', url: /\/tarifas$/, title: 'Tarifas · ParkDesk' },
  { link: 'Mi local', url: /\/local$/, title: 'Mi local · ParkDesk' },
  { link: 'Perfil', url: /\/perfil$/, title: 'Perfil · ParkDesk' },
];

test.describe('menú lateral', () => {
  for (const s of screens) {
    test(`navega a ${s.link}`, async ({ page }) => {
      await page.goto('/panel');
      const nav = page.getByRole('navigation', { name: 'Principal' });

      await nav.getByRole('link', { name: s.link, exact: true }).click();

      await expect(page).toHaveURL(s.url);
      await expect(page).toHaveTitle(s.title);
      await expect(page.getByRole('heading', { level: 1, name: s.link, exact: true })).toBeVisible();
      await expect(nav.getByRole('link', { name: s.link, exact: true })).toHaveClass(/active/);
    });
  }

  test('la barra superior muestra el usuario', async ({ page }) => {
    await page.goto('/panel');
    await expect(page.locator('.topbar .user-name')).toHaveText('admin');
  });
});

test.describe('pantalla chica', () => {
  test.use({ viewport: { width: 800, height: 900 } });

  test('el menú se abre con el botón y se cierra al elegir una pantalla', async ({ page }) => {
    await page.goto('/panel');
    const sidebar = page.locator('aside.sidebar');
    await expect(sidebar).not.toHaveClass(/open/);

    await page.getByRole('button', { name: 'Abrir menú' }).click();
    await expect(sidebar).toHaveClass(/open/);

    await page.getByRole('navigation', { name: 'Principal' }).getByRole('link', { name: 'Reportes' }).click();
    await expect(page).toHaveURL(/\/reportes$/);
    await expect(sidebar).not.toHaveClass(/open/);
  });
});
