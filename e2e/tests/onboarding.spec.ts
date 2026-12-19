import { expect, test } from '@playwright/test';
import { INITIAL_PASSWORD, PASSWORD, USERNAME } from '../support/fixtures';
import { loginViaUi } from '../support/ui';

test.describe.serial('primer ingreso', () => {
  test('credenciales incorrectas muestran un aviso y no dejan entrar', async ({ page }) => {
    await page.goto('/login');
    await loginViaUi(page, USERNAME, 'clave-equivocada-1');

    await expect(page.getByRole('alert')).toContainText('Usuario o contraseña incorrectos');
    await expect(page).toHaveURL(/\/login$/);
  });

  test('el admin inicial debe cambiar la contraseña antes de usar el sistema', async ({ page }) => {
    await page.goto('/login');
    await loginViaUi(page, USERNAME, INITIAL_PASSWORD);

    await expect(page).toHaveURL(/\/cambiar-clave$/);
    await expect(page.getByRole('heading', { level: 1, name: 'Cambiar contraseña' })).toBeVisible();
    await expect(page.getByText('tenés que elegir una contraseña nueva')).toBeVisible();

    await test.step('no puede ir a otras rutas, ni recargando', async () => {
      for (const path of ['/panel', '/reportes']) {
        await page.goto(path);
        await expect(page).toHaveURL(/\/cambiar-clave$/);
      }
    });

    const current = page.locator('#currentPassword');
    const next = page.locator('#newPassword');
    const confirm = page.locator('#confirmPassword');
    const save = page.getByRole('button', { name: 'Guardar contraseña' });

    await test.step('rechaza una contraseña débil', async () => {
      await current.fill(INITIAL_PASSWORD);
      await next.fill('corta1');
      await confirm.fill('corta1');
      await save.click();
      await expect(page.getByText(/Debe tener al menos 8 caracteres/)).toBeVisible();
    });

    await test.step('rechaza si no coinciden', async () => {
      await next.fill(PASSWORD);
      await confirm.fill('Otra-clave-789');
      await save.click();
      await expect(page.getByText('Las contraseñas no coinciden.')).toBeVisible();
    });

    await test.step('rechaza si es igual a la actual', async () => {
      await next.fill(INITIAL_PASSWORD);
      await confirm.fill(INITIAL_PASSWORD);
      await save.click();
      await expect(page.getByRole('alert')).toContainText('distinta de la actual');
    });

    await test.step('rechaza si la contraseña actual es incorrecta (error del servidor)', async () => {
      await current.fill('incorrecta-123');
      await next.fill(PASSWORD);
      await confirm.fill(PASSWORD);
      await save.click();
      await expect(page.getByRole('alert')).toContainText('La contraseña actual es incorrecta');
    });

    await test.step('con los datos correctos entra al panel', async () => {
      await current.fill(INITIAL_PASSWORD);
      await save.click();
      await expect(page).toHaveURL(/\/panel$/);
      await expect(page.getByRole('status').filter({ hasText: 'Contraseña actualizada.' })).toBeVisible();
    });
  });

  test('la contraseña inicial deja de valer y la nueva entra sin obligar a cambiarla', async ({ page }) => {
    await page.goto('/login');

    await loginViaUi(page, USERNAME, INITIAL_PASSWORD);
    await expect(page.getByRole('alert')).toContainText('Usuario o contraseña incorrectos');

    await loginViaUi(page, USERNAME, PASSWORD);
    await expect(page).toHaveURL(/\/panel$/);
  });
});
