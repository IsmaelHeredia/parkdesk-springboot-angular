import {
  addDaysIso, formatDate, formatDateTime, formatDay, formatInt, formatMinutes, formatMoney, formatTime, todayIso,
} from './format';

describe('format', () => {
  it('formatea dinero en pesos argentinos', () => {
    expect(formatMoney(2500)).toMatch(/^\$\s?2\.500$/);
    expect(formatMoney(1250.5)).toMatch(/^\$\s?1\.250,5$/);
    expect(formatMoney(0)).toMatch(/^\$\s?0$/);
  });

  it('formatea enteros con separador de miles', () => {
    expect(formatInt(1234567)).toBe('1.234.567');
  });

  it('formatea fechas sin pasar por la zona horaria', () => {
    expect(formatDay('2026-11-25')).toBe('25/11');
    expect(formatDate('2026-11-25')).toBe('25/11/2026');
  });

  it('muestra horas en horario argentino (UTC-3)', () => {
    expect(formatTime('2026-11-28T15:00:00Z')).toBe('12:00');
    expect(formatDateTime('2026-11-28T15:05:00Z')).toBe('28/11/2026 12:05');
  });

  it('la medianoche se muestra como 00:00 y no como 24:00', () => {
    expect(formatTime('2026-11-28T03:00:00Z')).toBe('00:00');
    expect(formatDateTime('2026-11-28T03:05:00Z')).toBe('28/11/2026 00:05');
  });

  it('todayIso devuelve AAAA-MM-DD', () => {
    expect(todayIso()).toMatch(/^\d{4}-\d{2}-\d{2}$/);
  });

  it('suma días cruzando meses, años y bisiestos', () => {
    expect(addDaysIso('2026-11-30', 1)).toBe('2026-12-01');
    expect(addDaysIso('2026-12-31', 1)).toBe('2027-01-01');
    expect(addDaysIso('2028-02-28', 1)).toBe('2028-02-29');
    expect(addDaysIso('2026-11-28', -29)).toBe('2026-10-30');
  });

  it('formatea minutos como horas y minutos', () => {
    expect(formatMinutes(45)).toBe('45 min');
    expect(formatMinutes(135)).toBe('2 h 15 min');
    expect(formatMinutes(125)).toBe('2 h 05 min');
    expect(formatMinutes(0)).toBe('0 min');
  });
});
