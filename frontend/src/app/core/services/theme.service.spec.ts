import { TestBed } from '@angular/core/testing';
import { ThemeService } from './theme.service';

describe('ThemeService', () => {
  const root = document.documentElement;

  beforeEach(() => {
    localStorage.clear();
    root.setAttribute('data-theme', 'dark');
    document.head.innerHTML = '<meta name="theme-color" content="#282828">';
  });

  it('toma el tema que dejó fijado index.html', () => {
    root.setAttribute('data-theme', 'light');
    expect(TestBed.inject(ThemeService).theme()).toBe('light');
  });

  it('alterna, lo aplica al documento y lo recuerda', () => {
    const service = TestBed.inject(ThemeService);

    service.toggle();

    expect(service.theme()).toBe('light');
    expect(root.getAttribute('data-theme')).toBe('light');
    expect(localStorage.getItem('parking.theme')).toBe('light');
    expect(document.querySelector('meta[name="theme-color"]')?.getAttribute('content')).toBe('#ebdbb2');

    service.toggle();
    expect(service.theme()).toBe('dark');
    expect(root.getAttribute('data-theme')).toBe('dark');
  });

  it('si el almacenamiento falla, igual aplica el tema', () => {
    const service = TestBed.inject(ThemeService);
    const spy = jest.spyOn(Storage.prototype, 'setItem').mockImplementation(() => {
      throw new Error('bloqueado');
    });

    expect(() => service.set('light')).not.toThrow();
    expect(root.getAttribute('data-theme')).toBe('light');

    spy.mockRestore();
  });
});
