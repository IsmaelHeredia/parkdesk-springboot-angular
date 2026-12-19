import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { AuthService } from '../../../core/auth/auth.service';
import { Icon } from '../../../shared/components/icon/icon';
import { ThemeToggle } from '../../../shared/components/theme-toggle/theme-toggle';
import { apiErrorMessage } from '../../../shared/utils/api-error';

@Component({
  selector: 'app-login-page',
  imports: [ReactiveFormsModule, Icon, ThemeToggle],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="auth-page">
      <div class="auth-theme"><app-theme-toggle /></div>

      <div class="auth-card">
        <span class="brand-mark"><app-icon name="car" [size]="22" /></span>
        <h1>ParkDesk</h1>
        <p class="subtitle">Ingresá con tu usuario para continuar.</p>

        @if (error(); as message) {
          <div class="alert alert-danger" role="alert">{{ message }}</div>
        }

        <form [formGroup]="form" (ngSubmit)="submit()" novalidate>
          <div class="field">
            <label for="username">Usuario</label>
            <input
              id="username"
              class="input"
              type="text"
              formControlName="username"
              autocomplete="username"
              autocapitalize="none"
              spellcheck="false"
              autofocus
              [class.is-invalid]="invalid('username')"
            />
            @if (invalid('username')) {
              <p class="field-error">Ingresá tu usuario.</p>
            }
          </div>

          <div class="field">
            <label for="password">Contraseña</label>
            <input
              id="password"
              class="input"
              type="password"
              formControlName="password"
              autocomplete="current-password"
              [class.is-invalid]="invalid('password')"
            />
            @if (invalid('password')) {
              <p class="field-error">Ingresá tu contraseña.</p>
            }
          </div>

          <button type="submit" class="btn btn-primary btn-block" [disabled]="loading()">
            @if (loading()) {
              <span class="spinner"></span>
            }
            Ingresar
          </button>
        </form>
      </div>
    </div>
  `,
})
export class LoginPage {
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);

  protected readonly loading = signal(false);
  protected readonly error = signal<string | null>(null);

  protected readonly form = this.fb.group({
    username: ['', [Validators.required, Validators.maxLength(50)]],
    password: ['', [Validators.required, Validators.maxLength(128)]],
  });

  protected invalid(name: 'username' | 'password'): boolean {
    const control = this.form.controls[name];
    return control.invalid && control.touched;
  }

  protected submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.loading.set(true);
    this.error.set(null);

    const { username, password } = this.form.getRawValue();
    this.auth.login(username, password).subscribe({
      next: () => void this.router.navigateByUrl(this.safeReturnUrl()),
      error: (err: unknown) => {
        this.error.set(apiErrorMessage(err));
        this.loading.set(false);
      },
    });
  }

  private safeReturnUrl(): string {
    const raw = this.route.snapshot.queryParamMap.get('returnUrl');
    return raw && raw.startsWith('/') && !raw.startsWith('//') && !raw.startsWith('/login') ? raw : '/';
  }
}
