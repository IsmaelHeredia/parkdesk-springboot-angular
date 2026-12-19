import { expect, test as anonymous } from '@playwright/test';
import { SESSION_KEY, PASSWORD, test, USERNAME } from '../support/fixtures';
import { loginViaUi } from '../support/ui';

anonymous.describe('sin sesión', () => {
  anonymous('una ruta protegida lleva a /login y, al entrar, vuelve a esa ruta', async ({ page }) => {
    await page.goto('/reportes');
    await expect(page).toHaveURL(/\/login\?returnUrl=%2Freportes$/);

    await loginViaUi(page, USERNAME, PASSWORD);
    await expect(page).toHaveURL(/\/reportes$/);
    await expect(page.getByRole('heading', { level: 1, name: 'Reportes' })).toBeVisible();
  });

  anonymous('un token inválido guardado se descarta y lleva a /login', async ({ page }) => {
    await page.addInitScript((key) => {
      sessionStorage.setItem(
        key,
        JSON.stringify({ token: 'esto.no.es.un.jwt', expiresAt: new Date(Date.now() + 3_600_000).toISOString() }),
      );
    }, SESSION_KEY);

    await page.goto('/panel');

    await expect(page).toHaveURL(/\/login/);
  });
});

test.describe('con sesión', () => {
  test('/login redirige al panel', async ({ page }) => {
    await page.goto('/login');
    await expect(page).toHaveURL(/\/panel$/);
  });

  test('cerrar sesión borra el token y lleva a /login', async ({ page }) => {
    await page.goto('/panel');
    await page.getByRole('button', { name: 'Cerrar sesión' }).click();

    await expect(page).toHaveURL(/\/login$/);
    expect(await page.evaluate((key) => sessionStorage.getItem(key), SESSION_KEY)).toBeNull();
  });
});
