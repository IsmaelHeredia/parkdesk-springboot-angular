import { expectPrinted } from '../support/print';
import { expect, test } from '../support/fixtures';
import { registerVehicle, rowOf } from '../support/ui';

const toast = (page: import('@playwright/test').Page, text: string) =>
  page.getByRole('status').filter({ hasText: text });

test.describe('estacionamiento', () => {
  test.beforeEach(async ({ page }) => {
    await page.goto('/estacionamiento');
  });

  test('registra un ingreso, lo muestra en la lista y deja el formulario listo', async ({ page }) => {
    await registerVehicle(page, 'ab 123 cd');

    await expect(toast(page, 'Ingreso registrado: AB123CD')).toBeVisible();
    const row = rowOf(page, 'AB123CD');
    await expect(row).toBeVisible();
    await expect(row).toContainText('Auto');
    await expect(row).toContainText('Sin cargo');
    await expect(page.locator('#plate')).toHaveValue('');
    await expect(page.locator('#plate')).toBeFocused();
  });

  test('no deja ingresar dos veces la misma patente', async ({ page }) => {
    await registerVehicle(page, 'AC123CD');
    await expect(rowOf(page, 'AC123CD')).toBeVisible();

    await registerVehicle(page, 'ac-123-cd');

    await expect(page.getByRole('alert').filter({ hasText: 'ya se encuentra' })).toBeVisible();
  });

  test('valida la patente, y acepta una extranjera si se marca', async ({ page }) => {
    await page.getByRole('button', { name: 'Registrar ingreso' }).click();
    await expect(page.getByText('Ingresá la patente')).toBeVisible();

    await registerVehicle(page, 'XX');
    await expect(page.getByRole('alert')).toContainText('Patente inválida');

    await registerVehicle(page, 'ABCD123');
    await expect(page.getByRole('alert')).toContainText('Formato argentino inválido');

    await page.getByLabel('Patente extranjera u otro formato').check();
    await page.getByRole('button', { name: 'Registrar ingreso' }).click();
    await expect(toast(page, 'Ingreso registrado: ABCD123')).toBeVisible();
  });

  test('registra distintos tipos de vehículo', async ({ page }) => {
    await registerVehicle(page, 'MO123CD', 'Moto');
    await expect(rowOf(page, 'MO123CD')).toContainText('Moto');

    await registerVehicle(page, 'CM123CD', 'Camioneta');
    await expect(rowOf(page, 'CM123CD')).toContainText('Camioneta');
  });

  test('busca por patente ignorando mayúsculas, espacios y guiones', async ({ page }) => {
    await registerVehicle(page, 'BU123CD');
    await registerVehicle(page, 'BV123CD');
    await expect(rowOf(page, 'BV123CD')).toBeVisible();

    const search = page.getByRole('searchbox', { name: 'Buscar por patente' });
    await search.fill('bu-12');
    await expect(rowOf(page, 'BU123CD')).toBeVisible();
    await expect(rowOf(page, 'BV123CD')).toHaveCount(0);

    await search.fill('zzz');
    await expect(page.getByText('Ninguna patente coincide con la búsqueda.')).toBeVisible();

    await search.fill('');
    await expect(rowOf(page, 'BV123CD')).toBeVisible();
  });

  test('anula un ingreso, pide confirmación y libera la patente', async ({ page }) => {
    await registerVehicle(page, 'AN123CD');
    await rowOf(page, 'AN123CD').getByRole('button', { name: 'Anular' }).click();

    const dialog = page.getByRole('dialog', { name: 'Anular ingreso' });
    await expect(dialog).toContainText('AN123CD');
    await dialog.getByRole('button', { name: 'Anular ingreso' }).click();

    await expect(toast(page, 'Ingreso anulado: AN123CD')).toBeVisible();
    await expect(rowOf(page, 'AN123CD')).toHaveCount(0);

    await registerVehicle(page, 'AN123CD');
    await expect(toast(page, 'Ingreso registrado: AN123CD').last()).toBeVisible();
    await expect(rowOf(page, 'AN123CD')).toBeVisible();
  });

  test('"Volver" en la confirmación no anula nada, y Esc cierra la ventana', async ({ page }) => {
    await registerVehicle(page, 'VO123CD');
    await rowOf(page, 'VO123CD').getByRole('button', { name: 'Anular' }).click();
    const dialog = page.getByRole('dialog', { name: 'Anular ingreso' });

    await dialog.getByRole('button', { name: 'Volver' }).click();
    await expect(dialog).toHaveCount(0);

    await rowOf(page, 'VO123CD').getByRole('button', { name: 'Anular' }).click();
    await page.keyboard.press('Escape');
    await expect(dialog).toHaveCount(0);
    await expect(rowOf(page, 'VO123CD')).toBeVisible();
  });

  test('"Imprimir ticket al registrar" imprime solo y se recuerda', async ({ page }) => {
    await page.getByLabel('Imprimir ticket al registrar').check();

    await registerVehicle(page, 'AP123CD');

    const printed = await expectPrinted(page, 1);
    expect(printed).toContain('Comprobante de ingreso');
    expect(printed).toContain('AP123CD');

    await page.reload();
    await expect(page.getByLabel('Imprimir ticket al registrar')).toBeChecked();
  });
});
