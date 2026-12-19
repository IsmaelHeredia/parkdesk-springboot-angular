import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { VEHICLE_TYPES } from '../../../core/models/vehicle.model';
import { ToastService } from '../../../core/services/toast.service';
import { Modal } from '../../../shared/components/modal/modal';
import { apiErrorMessage } from '../../../shared/utils/api-error';
import { TariffsApi } from '../data-access/tariffs.api';
import { TariffPolicy } from '../data-access/tariffs.model';

const rateRules = [Validators.required, Validators.min(0.01), Validators.max(999_999_999)];

@Component({
  selector: 'app-tariffs-page',
  imports: [ReactiveFormsModule, Modal],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <header class="page-header">
      <div>
        <h1>Tarifas</h1>
        <p class="muted dash-sub">Los cambios valen para los cobros nuevos y el importe estimado. Las salidas ya cobradas no se modifican.</p>
      </div>
    </header>

    @if (error(); as message) {
      <div class="alert alert-danger" role="alert">{{ message }}</div>
    }

    @if (loading()) {
      <div class="empty-state"><span class="spinner"></span></div>
    } @else {
      <form [formGroup]="form" (ngSubmit)="save()" novalidate>
        <div class="tariff-grid">
          <section class="card" aria-labelledby="rules-title">
            <h2 id="rules-title" class="card-title">Reglas de cobro</h2>

            <div class="field">
              <label for="tolerance">Tolerancia (minutos)</label>
              <input id="tolerance" class="input" type="number" min="0" max="120" step="1" formControlName="toleranceMinutes" />
              <p class="hint">Hasta este tiempo la estadía es gratis. Si se supera, se cobra desde el minuto cero.</p>
              @if (invalid('toleranceMinutes')) {
                <p class="field-error">Ingresá un número entre 0 y 120.</p>
              }
            </div>

            <div class="field">
              <label for="fraction">Se cobra por fracciones de</label>
              <select id="fraction" class="input" formControlName="fractionMinutes">
                @for (f of fractions; track f) {
                  <option [ngValue]="f">{{ f === 60 ? '1 hora' : f + ' minutos' }}</option>
                }
              </select>
              <p class="hint">Cada fracción empezada se cobra completa (redondeo hacia arriba).</p>
            </div>

            <label class="check">
              <input type="checkbox" formControlName="noCap" />
              Sin tope diario
            </label>

            @if (!form.controls.noCap.value) {
              <div class="field">
                <label for="cap">Tope diario (horas de tarifa)</label>
                <input id="cap" class="input" type="number" min="1" max="24" step="1" formControlName="dailyCapHours" />
                <p class="hint">Cada bloque de 24 horas cuesta como máximo la tarifa por hora multiplicada por este número.</p>
                @if (invalid('dailyCapHours')) {
                  <p class="field-error">Ingresá un número entre 1 y 24.</p>
                }
              </div>
            }
          </section>

          <section class="card" aria-labelledby="rates-title">
            <h2 id="rates-title" class="card-title">Tarifa por hora</h2>
            <div formGroupName="rates">
              @for (t of types; track t.value) {
                <div class="field">
                  <label [for]="'rate-' + t.value">{{ t.label }} (ARS)</label>
                  <input
                    [id]="'rate-' + t.value"
                    class="input num"
                    type="number"
                    min="0.01"
                    step="0.01"
                    [formControlName]="t.value"
                    [class.is-invalid]="rateInvalid(t.value)"
                  />
                  @if (rateInvalid(t.value)) {
                    <p class="field-error">Ingresá un importe mayor a cero.</p>
                  }
                </div>
              }
            </div>
          </section>
        </div>

        <div class="form-actions">
          <button type="button" class="btn btn-ghost" (click)="confirmReset.set(true)" [disabled]="saving()">
            Restaurar valores por defecto
          </button>
          <button type="submit" class="btn btn-primary" [disabled]="saving() || form.pristine">
            @if (saving()) {
              <span class="spinner"></span>
            }
            Guardar cambios
          </button>
        </div>
      </form>
    }

    @if (confirmReset()) {
      <app-modal heading="Restaurar valores por defecto" (closed)="confirmReset.set(false)">
        <p class="muted">
          Se reemplazan todas las reglas y tarifas por las predeterminadas: tolerancia de 10 minutos, fracciones de 30
          minutos y tope diario de 8 horas.
        </p>
        <div class="modal-actions">
          <button type="button" class="btn btn-ghost" (click)="confirmReset.set(false)" [disabled]="saving()">Volver</button>
          <button type="button" class="btn btn-primary" (click)="reset()" [disabled]="saving()">Restaurar</button>
        </div>
      </app-modal>
    }
  `,
})
export class TariffsPage {
  private readonly api = inject(TariffsApi);
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly toast = inject(ToastService);

  protected readonly types = VEHICLE_TYPES;
  protected readonly fractions = [5, 10, 15, 20, 30, 60];

  protected readonly loading = signal(true);
  protected readonly saving = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly confirmReset = signal(false);

  protected readonly form = this.fb.group({
    toleranceMinutes: [10, [Validators.required, Validators.min(0), Validators.max(120)]],
    fractionMinutes: [30],
    noCap: [false],
    dailyCapHours: [8, [Validators.required, Validators.min(1), Validators.max(24)]],
    rates: this.fb.group({
      MOTORCYCLE: [1500, rateRules],
      CAR: [2500, rateRules],
      PICKUP: [3000, rateRules],
      VAN: [3500, rateRules],
      TRUCK: [5000, rateRules],
    }),
  });

  constructor() {
    this.form.controls.noCap.valueChanges.subscribe((noCap) => {
      const cap = this.form.controls.dailyCapHours;
      if (noCap) {
        cap.disable({ emitEvent: false });
      } else {
        cap.enable({ emitEvent: false });
      }
    });

    this.api.get().subscribe({
      next: (policy) => {
        this.fill(policy);
        this.loading.set(false);
      },
      error: (err: unknown) => {
        this.error.set(apiErrorMessage(err, 'No se pudieron cargar las tarifas.'));
        this.loading.set(false);
      },
    });
  }

  protected invalid(name: 'toleranceMinutes' | 'dailyCapHours'): boolean {
    const control = this.form.controls[name];
    return control.invalid && control.touched;
  }

  protected rateInvalid(type: (typeof VEHICLE_TYPES)[number]['value']): boolean {
    const control = this.form.controls.rates.controls[type];
    return control.invalid && control.touched;
  }

  protected save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const v = this.form.getRawValue();
    this.saving.set(true);
    this.error.set(null);

    this.api
      .update({
        toleranceMinutes: Number(v.toleranceMinutes),
        fractionMinutes: Number(v.fractionMinutes),
        dailyCapHours: v.noCap ? null : Number(v.dailyCapHours),
        hourlyRates: {
          MOTORCYCLE: Number(v.rates.MOTORCYCLE),
          CAR: Number(v.rates.CAR),
          PICKUP: Number(v.rates.PICKUP),
          VAN: Number(v.rates.VAN),
          TRUCK: Number(v.rates.TRUCK),
        },
      })
      .subscribe({
        next: (policy) => {
          this.fill(policy);
          this.saving.set(false);
          this.toast.success('Tarifas guardadas.');
        },
        error: (err: unknown) => {
          this.error.set(apiErrorMessage(err, 'No se pudieron guardar las tarifas.'));
          this.saving.set(false);
        },
      });
  }

  protected reset(): void {
    this.saving.set(true);
    this.api.reset().subscribe({
      next: (policy) => {
        this.fill(policy);
        this.saving.set(false);
        this.confirmReset.set(false);
        this.toast.success('Se restauraron los valores por defecto.');
      },
      error: (err: unknown) => {
        this.saving.set(false);
        this.confirmReset.set(false);
        this.toast.error(apiErrorMessage(err, 'No se pudo restaurar.'));
      },
    });
  }

  private fill(policy: TariffPolicy): void {
    const rate = (type: string): number => policy.rates.find((r) => r.vehicleType === type)?.hourlyRate ?? 0;
    const noCap = policy.dailyCapHours === null;
    this.form.reset({
      toleranceMinutes: policy.toleranceMinutes,
      fractionMinutes: policy.fractionMinutes,
      noCap,
      dailyCapHours: policy.dailyCapHours ?? 8,
      rates: {
        MOTORCYCLE: rate('MOTORCYCLE'),
        CAR: rate('CAR'),
        PICKUP: rate('PICKUP'),
        VAN: rate('VAN'),
        TRUCK: rate('TRUCK'),
      },
    });
    if (noCap) {
      this.form.controls.dailyCapHours.disable({ emitEvent: false });
    } else {
      this.form.controls.dailyCapHours.enable({ emitEvent: false });
    }
  }
}
