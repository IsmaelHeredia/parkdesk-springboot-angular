import { Page } from '@playwright/test';

export async function loginViaUi(page: Page, username: string, password: string): Promise<void> {
  await page.getByLabel('Usuario').fill(username);
  await page.getByLabel('Contraseña').fill(password);
  await page.getByRole('button', { name: 'Ingresar' }).click();
}

export async function registerVehicle(page: Page, plate: string, type = 'Auto'): Promise<void> {
  await page.locator('#plate').fill(plate);
  await page.locator('.type-option', { hasText: type }).click();
  await page.getByRole('button', { name: 'Registrar ingreso' }).click();
}

export const rowOf = (page: Page, plate: string) => page.getByRole('row').filter({ hasText: plate });
