import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { AuthService } from '../auth/auth.service';
import { authInterceptor } from './auth.interceptor';

describe('authInterceptor', () => {
  let client: HttpClient;
  let http: HttpTestingController;
  const auth = { token: jest.fn(), handleUnauthorized: jest.fn() };

  beforeEach(() => {
    auth.token.mockReset();
    auth.handleUnauthorized.mockReset();
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
        { provide: AuthService, useValue: auth },
      ],
    });
    client = TestBed.inject(HttpClient);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('agrega el Bearer token a las llamadas a /api', () => {
    auth.token.mockReturnValue('jwt-1');

    client.get('/api/dashboard').subscribe();

    expect(http.expectOne('/api/dashboard').request.headers.get('Authorization')).toBe('Bearer jwt-1');
  });

  it('no agrega header si no hay token', () => {
    auth.token.mockReturnValue(null);

    client.get('/api/dashboard').subscribe();

    expect(http.expectOne('/api/dashboard').request.headers.has('Authorization')).toBe(false);
  });

  it('no toca las llamadas que no son a /api (nunca filtra el token a otros sitios)', () => {
    auth.token.mockReturnValue('jwt-1');

    client.get('https://ejemplo.com/datos').subscribe();

    expect(http.expectOne('https://ejemplo.com/datos').request.headers.has('Authorization')).toBe(false);
  });

  it('ante un 401 cierra la sesión y propaga el error', () => {
    auth.token.mockReturnValue('jwt-1');
    const onError = jest.fn();

    client.get('/api/dashboard').subscribe({ error: onError });
    http.expectOne('/api/dashboard').flush({}, { status: 401, statusText: 'Unauthorized' });

    expect(auth.handleUnauthorized).toHaveBeenCalledTimes(1);
    expect(onError).toHaveBeenCalled();
  });

  it('un 401 del login no cierra sesión: son credenciales incorrectas', () => {
    auth.token.mockReturnValue(null);

    client.post('/api/auth/login', {}).subscribe({ error: () => undefined });
    http.expectOne('/api/auth/login').flush({}, { status: 401, statusText: 'Unauthorized' });

    expect(auth.handleUnauthorized).not.toHaveBeenCalled();
  });

  it('otros errores no cierran la sesión', () => {
    auth.token.mockReturnValue('jwt-1');

    client.get('/api/dashboard').subscribe({ error: () => undefined });
    http.expectOne('/api/dashboard').flush({}, { status: 500, statusText: 'Server Error' });

    expect(auth.handleUnauthorized).not.toHaveBeenCalled();
  });
});
