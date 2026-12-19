import { defineConfig, devices } from '@playwright/test';

export default defineConfig({
  testDir: './tests',
  outputDir: 'test-results',
  fullyParallel: false,
  workers: 1,
  retries: 0,
  forbidOnly: true,
  timeout: 30_000,
  expect: { timeout: 7_000 },
  reporter: [['list'], ['html', { open: 'never', outputFolder: 'playwright-report' }]],
  use: {
    baseURL: process.env.E2E_BASE_URL ?? 'http://web',
    locale: 'es-AR',
    timezoneId: 'America/Argentina/Buenos_Aires',
    colorScheme: 'dark',
    trace: 'retain-on-failure',
    screenshot: 'only-on-failure',
  },
  projects: [
    { name: 'onboarding', testMatch: /onboarding\.spec\.ts/, use: { ...devices['Desktop Chrome'] } },
    {
      name: 'app',
      testIgnore: /onboarding\.spec\.ts/,
      dependencies: ['onboarding'],
      use: { ...devices['Desktop Chrome'] },
    },
  ],
});
