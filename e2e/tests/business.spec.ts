import { resetBusiness } from '../support/api';
import { expect, test } from '../support/fixtures';
import { expectPrinted } from '../support/print';
import { registerVehicle, rowOf } from '../support/ui';

test.describe('mi local', () => {
  test.afterEach(async ({ request, session }) => {
    await resetBusiness(request, session);
  });

  test('guarda los datos, normaliza el CUIT y los imprime en el ticket', async ({ page }) => {
    await page.goto('/local');

    await page.locator('#name').fill('Cochera E2E');
    await page.locator('#address').fill('Av. Siempre Viva 123');
    await page.locator('#taxId').fill('20123456786');
    await page.locator('#phone').fill('+54 11 4444-5555');
    await page.locator('#footerNote').fill('Gracias por su visita');
    await page.locator('#pointOfSale').fill('3');
    await page.getByRole('button', { name: 'Guardar cambios' }).click();

    await expect(page.getByRole('status').filter({ hasText: 'Datos del local guardados.' })).toBeVisible();
    await expect(page.locator('#taxId')).toHaveValue('20-12345678-6');

    await page.reload();
    await expect(page.locator('#name')).toHaveValue('Cochera E2E');

    await page.goto('/estacionamiento');
    await registerVehicle(page, 'NG123CD');
    await rowOf(page, 'NG123CD').getByRole('button', { name: 'Ticket', exact: true }).click();

    const ticket = await expectPrinted(page, 1);
    expect(ticket).toContain('Cochera E2E');
    expect(ticket).toContain('Av. Siempre Viva 123');
    expect(ticket).toContain('CUIT: 20-12345678-6');
    expect(ticket).toContain('Gracias por su visita');
    expect(ticket).toMatch(/N° 0003-\d{6}/);
  });

  test('rechaza un CUIT mal formado o con dígito verificador incorrecto', async ({ page }) => {
    await page.goto('/local');

    await page.locator('#taxId').fill('1234');
    await page.getByRole('button', { name: 'Guardar cambios' }).click();
    await expect(page.getByText('El CUIT debe tener 11 dígitos')).toBeVisible();

    await page.locator('#taxId').fill('20-12345678-5');
    await page.getByRole('button', { name: 'Guardar cambios' }).click();
    await expect(page.getByRole('alert')).toContainText('dígito verificador');
  });
});
