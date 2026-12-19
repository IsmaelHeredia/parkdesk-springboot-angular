import { APIRequestContext, expect } from '@playwright/test';
import { Session } from './fixtures';

const auth = (session: Session) => ({ Authorization: `Bearer ${session.token}` });

export const DEFAULT_RATES = { MOTORCYCLE: 1500, CAR: 2500, PICKUP: 3000, VAN: 3500, TRUCK: 5000 };

export async function setTolerance(request: APIRequestContext, session: Session, minutes: number): Promise<void> {
  const res = await request.put('/api/tariffs', {
    headers: auth(session),
    data: { toleranceMinutes: minutes, fractionMinutes: 30, dailyCapHours: 8, hourlyRates: DEFAULT_RATES },
  });
  expect(res.ok(), 'PUT /api/tariffs').toBeTruthy();
}

export async function resetTariffs(request: APIRequestContext, session: Session): Promise<void> {
  const res = await request.post('/api/tariffs/reset', { headers: auth(session) });
  expect(res.ok(), 'POST /api/tariffs/reset').toBeTruthy();
}

export async function resetBusiness(request: APIRequestContext, session: Session): Promise<void> {
  const res = await request.put('/api/settings/business', {
    headers: auth(session),
    data: {
      name: 'Estacionamiento',
      address: '',
      taxId: '',
      phone: '',
      footerNote: 'Comprobante no válido como factura. Conserve este ticket.',
      pointOfSale: 1,
    },
  });
  expect(res.ok(), 'PUT /api/settings/business').toBeTruthy();
}
