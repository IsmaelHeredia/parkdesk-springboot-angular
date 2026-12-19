import { ChangeDetectionStrategy, Component, DestroyRef, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { DomSanitizer, SafeUrl } from '@angular/platform-browser';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../../core/auth/auth.service';
import { Profile } from '../../../core/models/auth.model';
import { ToastService } from '../../../core/services/toast.service';
import { UserAvatar } from '../../../shared/components/avatar/user-avatar';
import { apiErrorMessage } from '../../../shared/utils/api-error';
import { ProfileApi } from '../data-access/profile.api';

const ALLOWED_TYPES = ['image/png', 'image/jpeg', 'image/webp'];
const MAX_BYTES = 512 * 1024;

@Component({
  selector: 'app-profile-page',
  imports: [ReactiveFormsModule, RouterLink, UserAvatar],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <header class="page-header">
      <div>
        <h1>Perfil</h1>
        <p class="muted dash-sub">Usuario: <strong>{{ auth.profile()?.username }}</strong></p>
      </div>
    </header>

    <div class="settings-grid">
      <section class="card" aria-labelledby="avatar-title">
        <h2 id="avatar-title" class="card-title">Foto de perfil</h2>

        @if (avatarError(); as message) {
          <div class="alert alert-danger" role="alert">{{ message }}</div>
        }

        <div class="avatar-row">
          @if (preview(); as src) {
            <span class="avatar avatar-lg"><img [src]="src" alt="Vista previa de la nueva foto" /></span>
          } @else {
            <app-avatar [size]="96" />
          }

          <div class="avatar-actions">
            <label class="btn btn-sm file-btn">
              Elegir imagen
              <input #fileInput type="file" class="sr-only" accept="image/png,image/jpeg,image/webp" (change)="onFile($event)" />
            </label>
            <p class="hint">PNG, JPEG o WebP, hasta 512 KB.</p>
          </div>
        </div>

        <div class="form-actions end">
          @if (auth.profile()?.hasAvatar && !file()) {
            <button type="button" class="btn btn-danger" (click)="removeAvatar()" [disabled]="avatarBusy()">Quitar foto</button>
          }
          @if (file()) {
            <button type="button" class="btn btn-ghost" (click)="cancelPreview(fileInput)" [disabled]="avatarBusy()">Cancelar</button>
            <button type="button" class="btn btn-primary" (click)="uploadAvatar(fileInput)" [disabled]="avatarBusy()">
              @if (avatarBusy()) {
                <span class="spinner"></span>
              }
              Guardar foto
            </button>
          }
        </div>
      </section>

      <section class="card" aria-labelledby="username-title">
        <h2 id="username-title" class="card-title">Cambiar usuario</h2>

        @if (usernameError(); as message) {
          <div class="alert alert-danger" role="alert">{{ message }}</div>
        }

        <form [formGroup]="usernameForm" (ngSubmit)="changeUsername()" novalidate>
          <div class="field">
            <label for="newUsername">Usuario nuevo</label>
            <input
              id="newUsername"
              class="input"
              type="text"
              formControlName="newUsername"
              autocomplete="off"
              autocapitalize="none"
              spellcheck="false"
              [class.is-invalid]="usernameInvalid('newUsername')"
            />
            <p class="hint">De 3 a 30 caracteres: letras, números, punto, guion o guion bajo. Se guarda en minúsculas.</p>
            @if (usernameInvalid('newUsername')) {
              <p class="field-error">Formato de usuario inválido.</p>
            }
          </div>

          <div class="field">
            <label for="currentPassword">Contraseña actual</label>
            <input
              id="currentPassword"
              class="input"
              type="password"
              formControlName="currentPassword"
              autocomplete="current-password"
              [class.is-invalid]="usernameInvalid('currentPassword')"
            />
            @if (usernameInvalid('currentPassword')) {
              <p class="field-error">Ingresá tu contraseña actual.</p>
            }
          </div>

          <button type="submit" class="btn btn-primary" [disabled]="usernameBusy()">
            @if (usernameBusy()) {
              <span class="spinner"></span>
            }
            Cambiar usuario
          </button>
        </form>
      </section>

      <section class="card" aria-labelledby="password-title">
        <h2 id="password-title" class="card-title">Contraseña</h2>
        <p class="muted">Al cambiarla se cierran las demás sesiones abiertas con la contraseña anterior.</p>
        <a class="btn" routerLink="/cambiar-clave">Cambiar contraseña</a>
      </section>
    </div>
  `,
})
export class ProfilePage {
  protected readonly auth = inject(AuthService);
  private readonly api = inject(ProfileApi);
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly toast = inject(ToastService);
  private readonly sanitizer = inject(DomSanitizer);

  protected readonly file = signal<File | null>(null);
  protected readonly preview = signal<SafeUrl | null>(null);
  protected readonly avatarError = signal<string | null>(null);
  protected readonly avatarBusy = signal(false);

  protected readonly usernameError = signal<string | null>(null);
  protected readonly usernameBusy = signal(false);

  protected readonly usernameForm = this.fb.group({
    newUsername: ['', [Validators.required, Validators.pattern(/^[A-Za-z0-9._-]{3,30}$/)]],
    currentPassword: ['', [Validators.required, Validators.maxLength(128)]],
  });

  private previewUrl: string | null = null;

  constructor() {
    inject(DestroyRef).onDestroy(() => this.revokePreview());
  }

  protected usernameInvalid(name: 'newUsername' | 'currentPassword'): boolean {
    const control = this.usernameForm.controls[name];
    return control.invalid && control.touched;
  }

  protected onFile(event: Event): void {
    const input = event.target as HTMLInputElement;
    const chosen = input.files?.[0];
    this.avatarError.set(null);
    if (!chosen) {
      return;
    }
    if (!ALLOWED_TYPES.includes(chosen.type)) {
      this.avatarError.set('Formato no permitido. Usá una imagen PNG, JPEG o WebP.');
      input.value = '';
      return;
    }
    if (chosen.size > MAX_BYTES) {
      this.avatarError.set('La imagen supera el máximo de 512 KB.');
      input.value = '';
      return;
    }
    this.revokePreview();
    this.previewUrl = URL.createObjectURL(chosen);
    this.preview.set(this.sanitizer.bypassSecurityTrustUrl(this.previewUrl));
    this.file.set(chosen);
  }

  protected cancelPreview(input: HTMLInputElement): void {
    this.revokePreview();
    this.file.set(null);
    input.value = '';
  }

  protected uploadAvatar(input: HTMLInputElement): void {
    const chosen = this.file();
    if (!chosen) {
      return;
    }
    this.avatarBusy.set(true);
    this.avatarError.set(null);
    this.api.uploadAvatar(chosen).subscribe({
      next: (profile) => {
        this.afterAvatar(profile, input);
        this.toast.success('Foto actualizada.');
      },
      error: (err: unknown) => {
        this.avatarError.set(apiErrorMessage(err, 'No se pudo subir la foto.'));
        this.avatarBusy.set(false);
      },
    });
  }

  protected removeAvatar(): void {
    this.avatarBusy.set(true);
    this.avatarError.set(null);
    this.api.removeAvatar().subscribe({
      next: (profile) => {
        this.auth.applyProfile(profile);
        this.avatarBusy.set(false);
        this.toast.success('Foto eliminada.');
      },
      error: (err: unknown) => {
        this.avatarError.set(apiErrorMessage(err, 'No se pudo quitar la foto.'));
        this.avatarBusy.set(false);
      },
    });
  }

  protected changeUsername(): void {
    if (this.usernameForm.invalid) {
      this.usernameForm.markAllAsTouched();
      return;
    }
    const { newUsername, currentPassword } = this.usernameForm.getRawValue();
    this.usernameBusy.set(true);
    this.usernameError.set(null);

    this.api.changeUsername(currentPassword, newUsername.trim()).subscribe({
      next: (profile) => {
        this.auth.applyProfile(profile);
        this.usernameForm.reset();
        this.usernameBusy.set(false);
        this.toast.success(`Usuario actualizado: ${profile.username}`);
      },
      error: (err: unknown) => {
        this.usernameError.set(apiErrorMessage(err, 'No se pudo cambiar el usuario.'));
        this.usernameBusy.set(false);
      },
    });
  }

  private afterAvatar(profile: Profile, input: HTMLInputElement): void {
    this.auth.applyProfile(profile);
    this.cancelPreview(input);
    this.avatarBusy.set(false);
  }

  private revokePreview(): void {
    if (this.previewUrl) {
      URL.revokeObjectURL(this.previewUrl);
      this.previewUrl = null;
    }
    this.preview.set(null);
  }
}
