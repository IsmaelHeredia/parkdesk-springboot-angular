import { expect, PASSWORD, test, USERNAME } from '../support/fixtures';

const PNG = Buffer.from(
  'iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg==',
  'base64',
);

test.describe('perfil', () => {
  test.afterEach(async ({ request }) => {
    const res = await request.post('/api/auth/login', { data: { username: 'caja.norte', password: PASSWORD } });
    if (res.ok()) {
      const { token } = (await res.json()) as { token: string };
      await request.put('/api/profile/username', {
        headers: { Authorization: `Bearer ${token}` },
        data: { currentPassword: PASSWORD, newUsername: USERNAME },
      });
    }
  });

  test('sube una foto con vista previa, aparece en la barra superior y se puede quitar', async ({ page }) => {
    await page.goto('/perfil');

    await page.locator('input[type=file]').setInputFiles({ name: 'foto.png', mimeType: 'image/png', buffer: PNG });
    await expect(page.getByAltText('Vista previa de la nueva foto')).toBeVisible();

    await page.getByRole('button', { name: 'Guardar foto' }).click();
    await expect(page.getByRole('status').filter({ hasText: 'Foto actualizada.' })).toBeVisible();
    await expect(page.locator('.topbar .avatar img')).toBeVisible();

    await page.getByRole('button', { name: 'Quitar foto' }).click();
    await expect(page.getByRole('status').filter({ hasText: 'Foto eliminada.' })).toBeVisible();
    await expect(page.locator('.topbar .avatar img')).toHaveCount(0);
  });

  test('rechaza archivos que no son imagen o superan 512 KB', async ({ page }) => {
    await page.goto('/perfil');
    const input = page.locator('input[type=file]');

    await input.setInputFiles({ name: 'nota.txt', mimeType: 'text/plain', buffer: Buffer.from('hola') });
    await expect(page.getByRole('alert')).toContainText('Formato no permitido');

    await input.setInputFiles({ name: 'grande.png', mimeType: 'image/png', buffer: Buffer.alloc(513 * 1024) });
    await expect(page.getByRole('alert')).toContainText('supera el máximo de 512 KB');
    await expect(page.getByRole('button', { name: 'Guardar foto' })).toHaveCount(0);
  });

  test('cambia el usuario y lo refleja al instante; valida formato y contraseña', async ({ page }) => {
    await page.goto('/perfil');
    const change = page.getByRole('button', { name: 'Cambiar usuario' });

    await page.locator('#newUsername').fill('a b');
    await page.locator('#currentPassword').fill(PASSWORD);
    await change.click();
    await expect(page.getByText('Formato de usuario inválido.')).toBeVisible();

    await page.locator('#newUsername').fill('caja.norte');
    await page.locator('#currentPassword').fill('incorrecta-123');
    await change.click();
    await expect(page.getByRole('alert')).toContainText('La contraseña actual es incorrecta');

    await page.locator('#currentPassword').fill(PASSWORD);
    await change.click();
    await expect(page.getByRole('status').filter({ hasText: 'Usuario actualizado: caja.norte' })).toBeVisible();
    await expect(page.locator('.topbar .user-name')).toHaveText('caja.norte');
  });

  test('el botón de contraseña lleva a la pantalla de cambio', async ({ page }) => {
    await page.goto('/perfil');
    await page.getByRole('link', { name: 'Cambiar contraseña' }).click();

    await expect(page).toHaveURL(/\/cambiar-clave$/);
    await expect(page.getByText('Elegí una contraseña nueva para tu cuenta.')).toBeVisible();
  });
});
