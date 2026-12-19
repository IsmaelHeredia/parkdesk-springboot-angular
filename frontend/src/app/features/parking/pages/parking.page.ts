import { ChangeDetectionStrategy, Component, computed, ElementRef, inject, signal, viewChild } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { catchError, EMPTY, merge, Subject, switchMap, timer } from 'rxjs';
import { VEHICLE_TYPES, VehicleType, VehicleTypeOption } from '../../../core/models/vehicle.model';
import { ToastService } from '../../../core/services/toast.service';
import { Modal } from '../../../shared/components/modal/modal';
import { apiErrorMessage } from '../../../shared/utils/api-error';
import { formatDateTime, formatMoney } from '../../../shared/utils/format';
import { PrintService } from '../../tickets/data-access/print.service';
import { ParkingApi } from '../data-access/parking.api';
import { ParkingSession } from '../data-access/parking.model';

interface PendingAction {
  kind: 'checkout' | 'cancel';
  session: ParkingSession;
}

const REFRESH_MS = 30_000;
const AUTO_PRINT_KEY = 'parking.autoPrintEntry';

@Component({
  selector: 'app-parking-page',
  imports: [ReactiveFormsModule, Modal],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <header class="page-header">
      <div>
        <h1>Estacionamiento</h1>
        <p class="muted dash-sub">{{ sessions().length }} {{ sessions().length === 1 ? 'vehículo adentro' : 'vehículos adentro' }}</p>
      </div>
      <button type="button" class="btn btn-sm" (click)="reload()" [disabled]="loading()">
        @if (loading()) {
          <span class="spinner"></span>
        }
        Actualizar
      </button>
    </header>

    <div class="parking-grid">
      <section class="card" aria-labelledby="checkin-title">
        <h2 id="checkin-title" class="card-title">Registrar ingreso</h2>

        @if (formError(); as message) {
          <div class="alert alert-danger" role="alert">{{ message }}</div>
        }

        <form [formGroup]="form" (ngSubmit)="submit()" novalidate>
          <div class="field">
            <label for="plate">Patente</label>
            <input
              #plateInput
              id="plate"
              class="input plate-input"
              type="text"
              formControlName="plate"
              maxlength="20"
              autocomplete="off"
              autocapitalize="characters"
              spellcheck="false"
              placeholder="AB123CD"
              [class.is-invalid]="plateInvalid()"
            />
            @if (plateInvalid()) {
              <p class="field-error">Ingresá la patente (solo letras y números).</p>
            }
          </div>

          <label class="check">
            <input type="checkbox" formControlName="foreignPlate" />
            Patente extranjera u otro formato
          </label>

          <fieldset class="type-picker">
            <legend>Tipo de vehículo</legend>
            <div class="type-options">
              @for (t of types(); track t.value) {
                <label class="type-option">
                  <input type="radio" class="sr-only" formControlName="vehicleType" [value]="t.value" />
                  {{ t.label }}
                </label>
              }
            </div>
          </fieldset>

          <label class="check">
            <input type="checkbox" [checked]="autoPrint()" (change)="onAutoPrint($event)" />
            Imprimir ticket al registrar
          </label>

          <button type="submit" class="btn btn-primary btn-block" [disabled]="submitting()">
            @if (submitting()) {
              <span class="spinner"></span>
            }
            Registrar ingreso
          </button>
        </form>
      </section>

      <section class="card" aria-labelledby="active-title">
        <div class="list-head">
          <h2 id="active-title" class="card-title">Vehículos adentro</h2>
          <input
            class="input search"
            type="search"
            placeholder="Buscar patente"
            aria-label="Buscar por patente"
            autocomplete="off"
            [value]="query()"
            (input)="onSearch($event)"
          />
        </div>

        @if (error(); as message) {
          <div class="alert alert-danger" role="alert">{{ message }}</div>
        }

        @if (loading() && sessions().length === 0) {
          <div class="empty-state"><span class="spinner"></span></div>
        } @else if (filtered().length === 0) {
          <p class="empty-state">
            {{ sessions().length === 0 ? 'No hay vehículos adentro.' : 'Ninguna patente coincide con la búsqueda.' }}
          </p>
        } @else {
          <div class="table-wrap">
            <table class="table">
              <thead>
                <tr>
                  <th>Patente</th>
                  <th>Tipo</th>
                  <th>Ingreso</th>
                  <th>Tiempo</th>
                  <th class="right">A cobrar</th>
                  <th><span class="sr-only">Acciones</span></th>
                </tr>
              </thead>
              <tbody>
                @for (s of filtered(); track s.id) {
                  <tr>
                    <td><span class="plate">{{ s.plate }}</span></td>
                    <td>{{ s.vehicleTypeLabel }}</td>
                    <td class="num">{{ dateTime(s.entryTime) }}</td>
                    <td class="num">{{ s.stayText }}</td>
                    <td class="right num">
                      @if (s.withinTolerance) {
                        <span class="badge badge-success">Sin cargo</span>
                      } @else {
                        <strong>{{ money(s.amount ?? 0) }}</strong>
                      }
                    </td>
                    <td class="right">
                      <div class="actions">
                        <button type="button" class="btn btn-sm btn-primary" (click)="ask('checkout', s)">Cobrar</button>
                        <button type="button" class="btn btn-sm" (click)="printEntry(s)" [disabled]="print.busy()">Ticket</button>
                        <button type="button" class="btn btn-sm btn-danger" (click)="ask('cancel', s)">Anular</button>
                      </div>
                    </td>
                  </tr>
                }
              </tbody>
            </table>
          </div>
        }
      </section>
    </div>

    @if (pending(); as p) {
      <app-modal [heading]="p.kind === 'checkout' ? 'Confirmar cobro' : 'Anular ingreso'" (closed)="closePending()">
        <dl class="summary">
          <dt>Patente</dt>
          <dd>{{ p.session.plate }}</dd>
          <dt>Vehículo</dt>
          <dd>{{ p.session.vehicleTypeLabel }}</dd>
          <dt>Ingreso</dt>
          <dd>{{ dateTime(p.session.entryTime) }}</dd>
          <dt>Tiempo</dt>
          <dd>{{ p.session.stayText }}</dd>
          @if (p.kind === 'checkout') {
            <dt>A cobrar (estimado)</dt>
            <dd>{{ p.session.withinTolerance ? 'Sin cargo' : money(p.session.amount ?? 0) }}</dd>
          }
        </dl>

        @if (p.kind === 'checkout') {
          <p class="muted">El importe final se calcula en el momento de confirmar.</p>
        } @else {
          <p class="muted">Se anula un ingreso cargado por error. No genera cobro ni comprobante.</p>
        }

        <div class="modal-actions">
          <button type="button" class="btn btn-ghost" (click)="closePending()" [disabled]="busy()">Volver</button>
          <button
            type="button"
            class="btn"
            [class.btn-primary]="p.kind === 'checkout'"
            [class.btn-danger]="p.kind === 'cancel'"
            (click)="execute()"
            [disabled]="busy()"
          >
            @if (busy()) {
              <span class="spinner"></span>
            }
            {{ p.kind === 'checkout' ? 'Confirmar cobro' : 'Anular ingreso' }}
          </button>
        </div>
      </app-modal>
    }

    @if (receipt(); as r) {
      <app-modal heading="Cobro registrado" (closed)="receipt.set(null)">
        <p class="receipt-total num">{{ r.withinTolerance ? 'Sin cargo' : money(r.amount ?? 0) }}</p>
        <dl class="summary">
          <dt>Patente</dt>
          <dd>{{ r.plate }}</dd>
          <dt>Salida</dt>
          <dd>{{ r.exitTime ? dateTime(r.exitTime) : '' }}</dd>
          <dt>Permanencia</dt>
          <dd>{{ r.stayText }}</dd>
        </dl>
        <div class="modal-actions">
          <button type="button" class="btn btn-ghost" (click)="receipt.set(null)">Cerrar</button>
          <button type="button" class="btn btn-primary" (click)="printReceipt(r)" [disabled]="print.busy()">
            Imprimir comprobante
          </button>
        </div>
      </app-modal>
    }
  `,
})
export class ParkingPage {
  private readonly api = inject(ParkingApi);
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly toast = inject(ToastService);
  protected readonly print = inject(PrintService);

  private readonly plateInput = viewChild<ElementRef<HTMLInputElement>>('plateInput');
  private readonly refresh$ = new Subject<void>();

  protected readonly money = formatMoney;
  protected readonly dateTime = formatDateTime;

  protected readonly types = signal<VehicleTypeOption[]>(VEHICLE_TYPES);
  protected readonly sessions = signal<ParkingSession[]>([]);
  protected readonly loading = signal(true);
  protected readonly error = signal<string | null>(null);
  protected readonly query = signal('');

  protected readonly submitting = signal(false);
  protected readonly formError = signal<string | null>(null);
  protected readonly autoPrint = signal(this.readAutoPrint());

  protected readonly pending = signal<PendingAction | null>(null);
  protected readonly busy = signal(false);
  protected readonly receipt = signal<ParkingSession | null>(null);

  protected readonly form = this.fb.group({
    plate: ['', [Validators.required, Validators.maxLength(20), Validators.pattern(/^[A-Za-z0-9 -]+$/)]],
    vehicleType: ['CAR' as VehicleType, [Validators.required]],
    foreignPlate: [false],
  });

  protected readonly filtered = computed(() => {
    const q = this.query().toUpperCase().replace(/[^A-Z0-9]/g, '');
    const list = this.sessions();
    return q ? list.filter((s) => s.plate.includes(q)) : list;
  });

  constructor() {
    this.api
      .vehicleTypes()
      .pipe(takeUntilDestroyed())
      .subscribe({ next: (types) => this.types.set(types), error: () => undefined });

    merge(timer(0, REFRESH_MS), this.refresh$)
      .pipe(
        switchMap(() =>
          this.api.active().pipe(
            catchError((err: unknown) => {
              this.error.set(apiErrorMessage(err, 'No se pudo cargar la lista de vehículos.'));
              this.loading.set(false);
              return EMPTY;
            }),
          ),
        ),
        takeUntilDestroyed(),
      )
      .subscribe((list) => {
        this.sessions.set(list);
        this.error.set(null);
        this.loading.set(false);
      });
  }

  protected plateInvalid(): boolean {
    const control = this.form.controls.plate;
    return control.invalid && control.touched;
  }

  protected submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const value = this.form.getRawValue();
    this.submitting.set(true);
    this.formError.set(null);

    this.api
      .checkIn({ plate: value.plate.trim(), vehicleType: value.vehicleType, foreignPlate: value.foreignPlate })
      .subscribe({
        next: (session) => {
          this.toast.success(`Ingreso registrado: ${session.plate}`);
          this.form.controls.plate.reset();
          this.form.controls.foreignPlate.setValue(false);
          this.submitting.set(false);
          this.refresh$.next();
          queueMicrotask(() => this.plateInput()?.nativeElement.focus());
          if (this.autoPrint()) {
            void this.print.printEntry(session.id);
          }
        },
        error: (err: unknown) => {
          this.formError.set(apiErrorMessage(err, 'No se pudo registrar el ingreso.'));
          this.submitting.set(false);
        },
      });
  }

  protected reload(): void {
    this.loading.set(true);
    this.refresh$.next();
  }

  protected onSearch(event: Event): void {
    this.query.set((event.target as HTMLInputElement).value);
  }

  protected onAutoPrint(event: Event): void {
    const checked = (event.target as HTMLInputElement).checked;
    this.autoPrint.set(checked);
    try {
      localStorage.setItem(AUTO_PRINT_KEY, checked ? '1' : '0');
    } catch {
    }
  }

  protected ask(kind: PendingAction['kind'], session: ParkingSession): void {
    this.pending.set({ kind, session });
  }

  protected closePending(): void {
    if (!this.busy()) {
      this.pending.set(null);
    }
  }

  protected execute(): void {
    const action = this.pending();
    if (!action || this.busy()) {
      return;
    }
    this.busy.set(true);
    const call = action.kind === 'checkout' ? this.api.checkOut(action.session.id) : this.api.cancel(action.session.id);

    call.subscribe({
      next: (result) => {
        this.busy.set(false);
        this.pending.set(null);
        if (action.kind === 'checkout') {
          this.receipt.set(result);
        } else {
          this.toast.success(`Ingreso anulado: ${result.plate}`);
        }
        this.refresh$.next();
      },
      error: (err: unknown) => {
        this.busy.set(false);
        this.pending.set(null);
        this.toast.error(apiErrorMessage(err, 'No se pudo completar la operación.'));
        this.refresh$.next();
      },
    });
  }

  protected printEntry(session: ParkingSession): void {
    void this.print.printEntry(session.id);
  }

  protected printReceipt(session: ParkingSession): void {
    void this.print.printPayment(session.id);
  }

  private readAutoPrint(): boolean {
    try {
      return localStorage.getItem(AUTO_PRINT_KEY) === '1';
    } catch {
      return false;
    }
  }
}
