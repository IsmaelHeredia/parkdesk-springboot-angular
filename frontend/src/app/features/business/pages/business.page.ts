import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ToastService } from '../../../core/services/toast.service';
import { apiErrorMessage } from '../../../shared/utils/api-error';
import { BusinessProfile } from '../../tickets/data-access/ticket.model';
import { BusinessApi } from '../data-access/business.api';

type FieldName = 'name' | 'address' | 'taxId' | 'phone' | 'footerNote' | 'pointOfSale';

@Component({
  selector: 'app-business-page',
  imports: [ReactiveFormsModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <header class="page-header">
      <div>
        <h1>Mi local</h1>
        <p class="muted dash-sub">Estos datos se imprimen en los tickets de ingreso y de pago.</p>
      </div>
    </header>

    @if (error(); as message) {
      <div class="alert alert-danger" role="alert">{{ message }}</div>
    }

    @if (loading()) {
      <div class="empty-state"><span class="spinner"></span></div>
    } @else {
      <form class="card form-narrow" [formGroup]="form" (ngSubmit)="save()" novalidate>
        <div class="field">
          <label for="name">Nombre del local</label>
          <input id="name" class="input" type="text" formControlName="name" maxlength="60" [class.is-invalid]="invalid('name')" />
          @if (invalid('name')) {
            <p class="field-error">El nombre es obligatorio (máximo 60 caracteres).</p>
          }
        </div>

        <div class="field">
          <label for="address">Dirección</label>
          <input id="address" class="input" type="text" formControlName="address" maxlength="120" [class.is-invalid]="invalid('address')" />
          @if (invalid('address')) {
            <p class="field-error">Máximo 120 caracteres.</p>
          }
        </div>

        <div class="field">
          <label for="taxId">CUIT (opcional)</label>
          <input
            id="taxId"
            class="input"
            type="text"
            inputmode="numeric"
            formControlName="taxId"
            maxlength="13"
            placeholder="20-12345678-6"
            [class.is-invalid]="invalid('taxId')"
          />
          <p class="hint">Se valida el dígito verificador al guardar.</p>
          @if (invalid('taxId')) {
            <p class="field-error">El CUIT debe tener 11 dígitos (formato XX-XXXXXXXX-X).</p>
          }
        </div>

        <div class="field">
          <label for="phone">Teléfono</label>
          <input id="phone" class="input" type="text" inputmode="tel" formControlName="phone" maxlength="30" [class.is-invalid]="invalid('phone')" />
          @if (invalid('phone')) {
            <p class="field-error">Solo números, espacios, +, guiones y paréntesis.</p>
          }
        </div>

        <div class="field">
          <label for="footerNote">Leyenda al pie del ticket</label>
          <textarea id="footerNote" class="input textarea" rows="3" formControlName="footerNote" maxlength="200"></textarea>
          <p class="hint">Como no se emite factura, conviene aclarar que el ticket no es válido como tal.</p>
        </div>

        <div class="field">
          <label for="pointOfSale">Punto de venta</label>
          <input id="pointOfSale" class="input num" type="number" min="1" max="9999" step="1" formControlName="pointOfSale" [class.is-invalid]="invalid('pointOfSale')" />
          <p class="hint">Es el prefijo del número de ticket (por ejemplo 0001-000123). Al cambiarlo, también cambia el prefijo de los tickets viejos al reimprimirlos.</p>
          @if (invalid('pointOfSale')) {
            <p class="field-error">Ingresá un número entre 1 y 9999.</p>
          }
        </div>

        <div class="form-actions end">
          <button type="submit" class="btn btn-primary" [disabled]="saving() || form.pristine">
            @if (saving()) {
              <span class="spinner"></span>
            }
            Guardar cambios
          </button>
        </div>
      </form>
    }
  `,
})
export class BusinessPage {
  private readonly api = inject(BusinessApi);
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly toast = inject(ToastService);

  protected readonly loading = signal(true);
  protected readonly saving = signal(false);
  protected readonly error = signal<string | null>(null);

  protected readonly form = this.fb.group({
    name: ['', [Validators.required, Validators.maxLength(60)]],
    address: ['', [Validators.maxLength(120)]],
    taxId: ['', [Validators.pattern(/^(\d{2}-?\d{8}-?\d)?$/)]],
    phone: ['', [Validators.maxLength(30), Validators.pattern(/^[0-9 +()-]*$/)]],
    footerNote: ['', [Validators.maxLength(200)]],
    pointOfSale: [1, [Validators.required, Validators.min(1), Validators.max(9999)]],
  });

  constructor() {
    this.api.get().subscribe({
      next: (profile) => {
        this.form.reset(profile);
        this.loading.set(false);
      },
      error: (err: unknown) => {
        this.error.set(apiErrorMessage(err, 'No se pudieron cargar los datos del local.'));
        this.loading.set(false);
      },
    });
  }

  protected invalid(name: FieldName): boolean {
    const control = this.form.controls[name];
    return control.invalid && control.touched;
  }

  protected save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const v = this.form.getRawValue();
    const body: BusinessProfile = {
      name: v.name.trim(),
      address: v.address.trim(),
      taxId: v.taxId.trim(),
      phone: v.phone.trim(),
      footerNote: v.footerNote.trim(),
      pointOfSale: Number(v.pointOfSale),
    };

    this.saving.set(true);
    this.error.set(null);
    this.api.update(body).subscribe({
      next: (saved) => {
        this.form.reset(saved);
        this.saving.set(false);
        this.toast.success('Datos del local guardados.');
      },
      error: (err: unknown) => {
        this.error.set(apiErrorMessage(err, 'No se pudieron guardar los datos.'));
        this.saving.set(false);
      },
    });
  }
}
