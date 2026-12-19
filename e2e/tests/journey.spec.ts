import { resetTariffs, setTolerance } from '../support/api';
import { expect, test } from '../support/fixtures';
import { expectPrinted } from '../support/print';
import { registerVehicle, rowOf } from '../support/ui';

const MONEY_1250 = /\$\s*1\.250/;
const PLATE = 'JR123CD';

test.describe('recorrido: ingreso → ticket → cobro → comprobante → panel → reportes', () => {
  test.beforeEach(async ({ request, session }) => {
    await setTolerance(request, session, 0);
  });

  test.afterEach(async ({ request, session }) => {
    await resetTariffs(request, session);
  });

  test('flujo completo', async ({ page }) => {
    let ticketNumber = '';

    await test.step('registra el ingreso y se estima el cobro', async () => {
      await page.goto('/estacionamiento');
      await registerVehicle(page, PLATE);
      await expect(rowOf(page, PLATE)).toContainText(MONEY_1250);
    });

    await test.step('el ticket de ingreso trae número, patente y fecha', async () => {
      await rowOf(page, PLATE).getByRole('button', { name: 'Ticket', exact: true }).click();
      const entry = await expectPrinted(page, 1);

      expect(entry).toContain('Comprobante de ingreso');
      expect(entry).toContain(PLATE);
      const match = /N° (\d{4}-\d{6})/.exec(entry);
      expect(match, 'número de ticket').not.toBeNull();
      ticketNumber = match![1];
    });

    await test.step('al imprimir se ve solo el ticket, en blanco y negro, aun con el tema oscuro', async () => {
      await expect(page.locator('html')).toHaveAttribute('data-theme', 'dark');
      await page.emulateMedia({ media: 'print' });

      const ticket = page.locator('.ticket');
      await expect(ticket).toBeVisible();
      await expect(page.locator('.app-screen')).toBeHidden();
      await expect(ticket).toHaveCSS('background-color', 'rgb(255, 255, 255)');
      await expect(ticket).toHaveCSS('color', 'rgb(0, 0, 0)');

      await page.emulateMedia({ media: null });
    });

    await test.step('cobra con confirmación y muestra el total', async () => {
      await rowOf(page, PLATE).getByRole('button', { name: 'Cobrar', exact: true }).click();
      const confirm = page.getByRole('dialog', { name: 'Confirmar cobro' });
      await expect(confirm).toContainText(PLATE);
      await confirm.getByRole('button', { name: 'Confirmar cobro' }).click();

      const receipt = page.getByRole('dialog', { name: 'Cobro registrado' });
      await expect(receipt).toContainText(MONEY_1250);
      await expect(receipt).toContainText(PLATE);
    });

    await test.step('el comprobante de pago lleva el mismo número que el ingreso', async () => {
      await page.getByRole('button', { name: 'Imprimir comprobante' }).click();
      const payment = await expectPrinted(page, 2);

      expect(payment).toContain('Comprobante de pago');
      expect(payment).toContain(`N° ${ticketNumber}`);
      expect(payment).toContain('TOTAL');
      expect(payment).toMatch(MONEY_1250);

      await page
        .getByRole('dialog', { name: 'Cobro registrado' })
        .getByRole('button', { name: 'Cerrar', exact: true })
        .click();
      await expect(rowOf(page, PLATE)).toHaveCount(0);
    });

    await test.step('el panel refleja la ganancia de hoy', async () => {
      await page.goto('/panel');
      await expect(page.locator('.kpi', { hasText: 'Ganancia de hoy' })).toContainText(MONEY_1250);
    });

    await test.step('reportes: aparece la salida y se puede reimprimir el comprobante', async () => {
      await page.goto('/reportes');
      await expect(page.locator('.kpi', { hasText: 'Salidas cobradas' })).toContainText(/Salidas cobradas\s*1\b/);
      await expect(page.locator('.kpi', { hasText: 'Ganancia' })).toContainText(MONEY_1250);

      const row = rowOf(page, PLATE);
      await expect(row).toContainText(MONEY_1250);
      await row.getByRole('button', { name: 'Comprobante' }).click();
      const reprinted = await expectPrinted(page, 1);
      expect(reprinted).toContain('Comprobante de pago');
      expect(reprinted).toContain(`N° ${ticketNumber}`);
    });

    await test.step('reportes: los filtros acotan el listado', async () => {
      await page.locator('#type').selectOption('MOTORCYCLE');
      await page.getByRole('button', { name: 'Aplicar' }).click();
      await expect(page.getByText('No hay salidas con esos filtros.')).toBeVisible();

      await page.locator('#type').selectOption('');
      await page.locator('#plate').fill('jr12');
      await page.getByRole('button', { name: 'Aplicar' }).click();
      await expect(rowOf(page, PLATE)).toBeVisible();
    });
  });
});
