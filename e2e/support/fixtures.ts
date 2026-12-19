import { APIRequestContext, expect, test as base } from '@playwright/test';
import { installPrintSpy } from './print';

export const USERNAME = 'admin';
export const INITIAL_PASSWORD = 'E2e-Inicial-123';
export const PASSWORD = 'E2e-Nueva-456';
export const SESSION_KEY = 'parking.session';

export interface Session {
  token: string;
  expiresAt: string;
}

export async function apiLogin(
  request: APIRequestContext,
  username = USERNAME,
  password = PASSWORD,
): Promise<Session> {
  const res = await request.post('/api/auth/login', { data: { username, password } });
  expect(res.ok(), 'login por API').toBeTruthy();
  const body = (await res.json()) as Session;
  return { token: body.token, expiresAt: body.expiresAt };
}

export const test = base.extend<{ session: Session }>({
  session: async ({ request }, use) => {
    await use(await apiLogin(request));
  },
  page: async ({ page, session }, use) => {
    await page.addInitScript(
      ([key, value]) => {
        if (!sessionStorage.getItem(key)) {
          sessionStorage.setItem(key, value);
        }
      },
      [SESSION_KEY, JSON.stringify(session)],
    );
    await installPrintSpy(page);
    await use(page);
  },
});

export { expect };
