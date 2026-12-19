import { expect, Page } from '@playwright/test';

type PrintWindow = Window & { __prints: string[] };

export async function installPrintSpy(page: Page): Promise<void> {
  await page.addInitScript(() => {
    const w = window as unknown as PrintWindow;
    w.__prints = [];
    window.print = () => {
      const area = document.querySelector('.print-area');
      w.__prints.push((area?.textContent ?? '').replace(/\s+/g, ' ').trim());
    };
  });
}

export async function expectPrinted(page: Page, count: number): Promise<string> {
  const read = () => page.evaluate(() => (window as unknown as PrintWindow).__prints);
  await expect.poll(async () => (await read()).length, { message: 'tickets impresos' }).toBe(count);
  return (await read())[count - 1];
}
