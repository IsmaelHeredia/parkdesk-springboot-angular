import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { LoginResult, Profile } from '../models/auth.model';
import { AuthService } from './auth.service';
import { AvatarService } from './avatar.service';

const STORAGE_KEY = 'parking.session';
const profile: Profile = { id: 'u1', username: 'admin', mustChangePassword: false, hasAvatar: false, avatarVersion: 0 };
const inOneHour = () => new Date(Date.now() + 3_600_000).toISOString();
const loginResult = (overrides: Partial<LoginResult> = {}): LoginResult => ({
  token: 'jwt-1', expiresAt: inOneHour(), profile, ...overrides,
});

describe('AuthService', () => {
  let http: HttpTestingController;
  const avatar = { sync: jest.fn() };

  function create(): AuthService {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([]),
        { provide: AvatarService, useValue: avatar },
      ],
    });
    http = TestBed.inject(HttpTestingController);
    return TestBed.inject(AuthService);
  }

  beforeEach(() => {
    sessionStorage.clear();
    avatar.sync.mockClear();
  });

  afterEach(() => http.verify());

  it('al iniciar sesión guarda token y perfil', () => {
    const service = create();

    service.login('admin', 'Clave-123').subscribe();
    const req = http.expectOne('/api/auth/login');
    expect(req.request.body).toEqual({ username: 'admin', password: 'Clave-123' });
    req.flush(loginResult());

    expect(service.isAuthenticated()).toBe(true);
    expect(service.token()).toBe('jwt-1');
    expect(service.profile()?.username).toBe('admin');
    expect(JSON.parse(sessionStorage.getItem(STORAGE_KEY) as string).token).toBe('jwt-1');
    expect(avatar.sync).toHaveBeenCalledWith(profile);
  });

  it('cambiar la contraseña reemplaza el token', () => {
    const service = create();

    service.changePassword('vieja', 'Nueva-clave-1').subscribe();
    http.expectOne('/api/profile/password').flush(loginResult({ token: 'jwt-2' }));

    expect(service.token()).toBe('jwt-2');
  });

  it('restore recupera el perfil si hay un token guardado y vigente', async () => {
    sessionStorage.setItem(STORAGE_KEY, JSON.stringify({ token: 'jwt-1', expiresAt: inOneHour() }));
    const service = create();

    const done = service.restore();
    http.expectOne('/api/profile').flush(profile);
    await done;

    expect(service.isAuthenticated()).toBe(true);
  });

  it('restore descarta un token vencido sin llamar al servidor', async () => {
    sessionStorage.setItem(
      STORAGE_KEY,
      JSON.stringify({ token: 'jwt-1', expiresAt: new Date(Date.now() - 1000).toISOString() }),
    );
    const service = create();

    await service.restore();

    http.expectNone('/api/profile');
    expect(service.isAuthenticated()).toBe(false);
    expect(sessionStorage.getItem(STORAGE_KEY)).toBeNull();
  });

  it('restore limpia la sesión si el servidor rechaza el token', async () => {
    sessionStorage.setItem(STORAGE_KEY, JSON.stringify({ token: 'jwt-1', expiresAt: inOneHour() }));
    const service = create();

    const done = service.restore();
    http.expectOne('/api/profile').flush({}, { status: 401, statusText: 'Unauthorized' });
    await done;

    expect(service.token()).toBeNull();
    expect(service.isAuthenticated()).toBe(false);
  });

  it('cerrar sesión limpia todo y lleva a /login', () => {
    const service = create();
    const navigate = jest.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);
    service.login('admin', 'x').subscribe();
    http.expectOne('/api/auth/login').flush(loginResult());

    service.logout();

    expect(service.isAuthenticated()).toBe(false);
    expect(service.token()).toBeNull();
    expect(sessionStorage.getItem(STORAGE_KEY)).toBeNull();
    expect(avatar.sync).toHaveBeenLastCalledWith(null);
    expect(navigate).toHaveBeenCalledWith(['/login']);
  });

  it('un 401 con sesión abierta cierra la sesión; sin sesión solo limpia', () => {
    const service = create();
    const navigate = jest.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);

    service.handleUnauthorized();
    expect(navigate).not.toHaveBeenCalled();

    service.login('admin', 'x').subscribe();
    http.expectOne('/api/auth/login').flush(loginResult());
    service.handleUnauthorized();
    expect(navigate).toHaveBeenCalledWith(['/login']);
  });

  it('applyProfile actualiza el perfil en memoria', () => {
    const service = create();

    service.applyProfile({ ...profile, username: 'caja.norte' });

    expect(service.profile()?.username).toBe('caja.norte');
  });
});
