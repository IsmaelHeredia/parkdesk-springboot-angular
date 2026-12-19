import { resetTariffs } from '../support/api';
import { expect, test } from '../support/fixtures';

test.describe('tarifas', () => {
  test.afterEach(async ({ request, session }) => {
    await resetTariffs(request, session);
  });

  test('carga los valores por defecto y "Guardar" espera a que haya cambios', async ({ page }) => {
    await page.goto('/tarifas');

    await expect(page.locator('#tolerance')).toHaveValue('10');
    await expect(page.locator('#fraction option:checked')).toHaveText('30 minutos');
    await expect(page.locator('#cap')).toHaveValue('8');
    await expect(page.locator('#rate-CAR')).toHaveValue('2500');
    await expect(page.getByRole('button', { name: 'Guardar cambios' })).toBeDisabled();
  });

  test('guarda, persiste al recargar y se puede restaurar', async ({ page }) => {
    await page.goto('/tarifas');

    await page.locator('#tolerance').fill('0');
    await page.getByLabel('Sin tope diario').check();
    await expect(page.locator('#cap')).toHaveCount(0);
    await page.getByRole('button', { name: 'Guardar cambios' }).click();
    await expect(page.getByRole('status').filter({ hasText: 'Tarifas guardadas.' })).toBeVisible();

    await page.reload();
    await expect(page.locator('#tolerance')).toHaveValue('0');
    await expect(page.getByLabel('Sin tope diario')).toBeChecked();

    await page.getByRole('button', { name: 'Restaurar valores por defecto' }).click();
    await page
      .getByRole('dialog', { name: 'Restaurar valores por defecto' })
      .getByRole('button', { name: 'Restaurar', exact: true })
      .click();

    await expect(page.getByRole('status').filter({ hasText: 'Se restauraron los valores por defecto.' })).toBeVisible();
    await expect(page.locator('#tolerance')).toHaveValue('10');
    await expect(page.getByLabel('Sin tope diario')).not.toBeChecked();
    await expect(page.locator('#cap')).toHaveValue('8');
  });

  test('valida los campos sin llamar al servidor', async ({ page }) => {
    await page.goto('/tarifas');

    await page.locator('#tolerance').fill('500');
    await page.getByRole('button', { name: 'Guardar cambios' }).click();
    await expect(page.getByText('Ingresá un número entre 0 y 120.')).toBeVisible();

    await page.locator('#tolerance').fill('10');
    await page.locator('#rate-CAR').fill('0');
    await page.getByRole('button', { name: 'Guardar cambios' }).click();
    await expect(page.getByText('Ingresá un importe mayor a cero.')).toBeVisible();

    await page.reload();
    await expect(page.locator('#rate-CAR')).toHaveValue('2500');
  });
});
