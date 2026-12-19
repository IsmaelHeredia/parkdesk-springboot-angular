import { HttpClient } from '@angular/common/http';
import { computed, inject, Injectable, signal } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, firstValueFrom, map, Observable, of, tap } from 'rxjs';
import { LoginResult, Profile } from '../models/auth.model';
import { AvatarService } from './avatar.service';

const STORAGE_KEY = 'parking.session';

interface StoredSession {
  token: string;
  expiresAt: string;
}

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);
  private readonly avatar = inject(AvatarService);

  private readonly session = signal<StoredSession | null>(this.readStorage());
  private readonly _profile = signal<Profile | null>(null);

  readonly profile = this._profile.asReadonly();
  readonly token = computed(() => this.session()?.token ?? null);

  isAuthenticated(): boolean {
    return this._profile() !== null && this.hasValidToken();
  }

  login(username: string, password: string): Observable<LoginResult> {
    return this.http
      .post<LoginResult>('/api/auth/login', { username, password })
      .pipe(tap((result) => this.setSession(result)));
  }

  changePassword(currentPassword: string, newPassword: string): Observable<LoginResult> {
    return this.http
      .put<LoginResult>('/api/profile/password', { currentPassword, newPassword })
      .pipe(tap((result) => this.setSession(result)));
  }

  applyProfile(profile: Profile): void {
    this._profile.set(profile);
    this.avatar.sync(profile);
  }

  logout(): void {
    this.clear();
    void this.router.navigate(['/login']);
  }

  handleUnauthorized(): void {
    if (this._profile()) {
      this.logout();
    } else {
      this.clear();
    }
  }

  restore(): Promise<void> {
    if (!this.hasValidToken()) {
      this.clear();
      return Promise.resolve();
    }
    return firstValueFrom(
      this.http.get<Profile>('/api/profile').pipe(
        tap((profile) => this.applyProfile(profile)),
        map(() => undefined),
        catchError(() => {
          this.clear();
          return of(undefined);
        }),
      ),
    );
  }

  private setSession(result: LoginResult): void {
    const stored: StoredSession = { token: result.token, expiresAt: result.expiresAt };
    this.session.set(stored);
    this.writeStorage(stored);
    this.applyProfile(result.profile);
  }

  private clear(): void {
    this.session.set(null);
    this._profile.set(null);
    this.avatar.sync(null);
    this.writeStorage(null);
  }

  private hasValidToken(): boolean {
    const s = this.session();
    return s !== null && new Date(s.expiresAt).getTime() > Date.now();
  }

  private readStorage(): StoredSession | null {
    try {
      const raw = sessionStorage.getItem(STORAGE_KEY);
      return raw ? (JSON.parse(raw) as StoredSession) : null;
    } catch {
      return null;
    }
  }

  private writeStorage(value: StoredSession | null): void {
    try {
      if (value) {
        sessionStorage.setItem(STORAGE_KEY, JSON.stringify(value));
      } else {
        sessionStorage.removeItem(STORAGE_KEY);
      }
    } catch {
    }
  }
}
