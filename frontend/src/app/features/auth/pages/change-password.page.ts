import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { AuthService } from '../../../core/auth/auth.service';
import { ToastService } from '../../../core/services/toast.service';
import { Icon } from '../../../shared/components/icon/icon';
import { ThemeToggle } from '../../../shared/components/theme-toggle/theme-toggle';
import { apiErrorMessage } from '../../../shared/utils/api-error';
import { fieldsMatch, passwordRules } from '../../../shared/utils/validators';

type FieldName = 'currentPassword' | 'newPassword' | 'confirmPassword';

@Component({
  selector: 'app-change-password-page',
  imports: [ReactiveFormsModule, Icon, ThemeToggle],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="auth-page">
      <div class="auth-theme"><app-theme-toggle /></div>

      <div class="auth-card">
        <span class="brand-mark"><app-icon name="user" [size]="22" /></span>
        <h1>Cambiar contraseña</h1>
        <p class="subtitle">
          @if (forced()) {
            Por seguridad, tenés que elegir una contraseña nueva antes de continuar.
          } @else {
            Elegí una contraseña nueva para tu cuenta.
          }
        </p>

        @if (error(); as message) {
          <div class="alert alert-danger" role="alert">{{ message }}</div>
        }

        <form [formGroup]="form" (ngSubmit)="submit()" novalidate>
          <div class="field">
            <label for="currentPassword">Contraseña actual</label>
            <input
              id="currentPassword"
              class="input"
              type="password"
              formControlName="currentPassword"
              autocomplete="current-password"
              [class.is-invalid]="invalid('currentPassword')"
            />
            @if (invalid('currentPassword')) {
              <p class="field-error">Ingresá tu contraseña actual.</p>
            }
          </div>

          <div class="field">
            <label for="newPassword">Contraseña nueva</label>
            <input
              id="newPassword"
              class="input"
              type="password"
              formControlName="newPassword"
              autocomplete="new-password"
              [class.is-invalid]="invalid('newPassword')"
            />
            <p class="hint">Mínimo 8 caracteres, con al menos una letra y un número.</p>
            @if (invalid('newPassword')) {
              <p class="field-error">
                @if (form.controls.newPassword.hasError('tooLong')) {
                  La contraseña es demasiado larga.
                } @else if (form.controls.newPassword.hasError('weak')) {
                  Debe tener al menos 8 caracteres, una letra y un número.
                } @else {
                  Ingresá la contraseña nueva.
                }
              </p>
            }
          </div>

          <div class="field">
            <label for="confirmPassword">Repetir contraseña nueva</label>
            <input
              id="confirmPassword"
              class="input"
              type="password"
              formControlName="confirmPassword"
              autocomplete="new-password"
              [class.is-invalid]="invalid('confirmPassword') || mismatch()"
            />
            @if (mismatch()) {
              <p class="field-error">Las contraseñas no coinciden.</p>
            }
          </div>

          <button type="submit" class="btn btn-primary btn-block" [disabled]="loading()">
            @if (loading()) {
              <span class="spinner"></span>
            }
            Guardar contraseña
          </button>

          @if (forced()) {
            <button type="button" class="btn btn-ghost btn-block" style="margin-top: 8px" (click)="auth.logout()">
              Cerrar sesión
            </button>
          }
        </form>
      </div>
    </div>
  `,
})
export class ChangePasswordPage {
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly router = inject(Router);
  private readonly toast = inject(ToastService);
  protected readonly auth = inject(AuthService);

  protected readonly forced = computed(() => this.auth.profile()?.mustChangePassword === true);
  protected readonly loading = signal(false);
  protected readonly error = signal<string | null>(null);

  protected readonly form = this.fb.group(
    {
      currentPassword: ['', [Validators.required, Validators.maxLength(128)]],
      newPassword: ['', [Validators.required, Validators.maxLength(128), passwordRules]],
      confirmPassword: ['', [Validators.required]],
    },
    { validators: [fieldsMatch('newPassword', 'confirmPassword')] },
  );

  protected invalid(name: FieldName): boolean {
    const control = this.form.controls[name];
    return control.invalid && control.touched;
  }

  protected mismatch(): boolean {
    return this.form.hasError('mismatch') && this.form.controls.confirmPassword.touched;
  }

  protected submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const { currentPassword, newPassword } = this.form.getRawValue();
    if (currentPassword === newPassword) {
      this.error.set('La contraseña nueva debe ser distinta de la actual.');
      return;
    }

    this.loading.set(true);
    this.error.set(null);
    this.auth.changePassword(currentPassword, newPassword).subscribe({
      next: () => {
        this.toast.success('Contraseña actualizada.');
        void this.router.navigateByUrl('/');
      },
      error: (err: unknown) => {
        this.error.set(apiErrorMessage(err));
        this.loading.set(false);
      },
    });
  }
}
