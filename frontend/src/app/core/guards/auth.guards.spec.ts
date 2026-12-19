import { TestBed } from '@angular/core/testing';
import { ActivatedRouteSnapshot, provideRouter, Router, RouterStateSnapshot, UrlTree } from '@angular/router';
import { AuthService } from '../auth/auth.service';
import { authGuard, guestGuard } from './auth.guards';

describe('guards', () => {
  const auth = { isAuthenticated: jest.fn(), profile: jest.fn() };
  const route = {} as ActivatedRouteSnapshot;
  const stateOf = (url: string) => ({ url }) as RouterStateSnapshot;

  const run = (guard: typeof authGuard, url = '/panel') =>
    TestBed.runInInjectionContext(() => guard(route, stateOf(url)));
  const asUrl = (result: unknown): string => TestBed.inject(Router).serializeUrl(result as UrlTree);

  beforeEach(() => {
    auth.isAuthenticated.mockReset();
    auth.profile.mockReset();
    TestBed.configureTestingModule({
      providers: [provideRouter([]), { provide: AuthService, useValue: auth }],
    });
  });

  describe('authGuard', () => {
    it('sin sesión redirige a /login y recuerda a dónde iba', () => {
      auth.isAuthenticated.mockReturnValue(false);

      expect(asUrl(run(authGuard, '/reportes'))).toBe('/login?returnUrl=%2Freportes');
    });

    it('sin sesión y en la raíz no agrega returnUrl', () => {
      auth.isAuthenticated.mockReturnValue(false);

      expect(asUrl(run(authGuard, '/'))).toBe('/login');
    });

    it('con sesión deja pasar', () => {
      auth.isAuthenticated.mockReturnValue(true);
      auth.profile.mockReturnValue({ mustChangePassword: false });

      expect(run(authGuard)).toBe(true);
    });

    it('si debe cambiar la contraseña inicial, solo deja ir a /cambiar-clave', () => {
      auth.isAuthenticated.mockReturnValue(true);
      auth.profile.mockReturnValue({ mustChangePassword: true });

      expect(asUrl(run(authGuard, '/panel'))).toBe('/cambiar-clave');
      expect(run(authGuard, '/cambiar-clave')).toBe(true);
    });
  });

  describe('guestGuard', () => {
    it('deja ver /login si no hay sesión', () => {
      auth.isAuthenticated.mockReturnValue(false);

      expect(run(guestGuard)).toBe(true);
    });

    it('con sesión redirige al panel', () => {
      auth.isAuthenticated.mockReturnValue(true);

      expect(asUrl(run(guestGuard))).toBe('/');
    });
  });
});
