import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Subscription } from 'rxjs';
import { VEHICLE_TYPES } from '../../../core/models/vehicle.model';
import { ChartComponent, ChartSeries } from '../../../shared/components/chart/chart';
import { apiErrorMessage } from '../../../shared/utils/api-error';
import {
  addDaysIso, formatDate, formatDateTime, formatDay, formatInt, formatMinutes, formatMoney, todayIso,
} from '../../../shared/utils/format';
import { PrintService } from '../../tickets/data-access/print.service';
import { ReportsApi } from '../data-access/reports.api';
import { RevenueSummary, SessionReportPage, SessionReportRow } from '../data-access/reports.model';

interface Filters {
  from: string;
  to: string;
  type: string;
  plate: string;
}

const PAGE_SIZE = 20;

@Component({
  selector: 'app-reports-page',
  imports: [ReactiveFormsModule, ChartComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <header class="page-header">
      <div>
        <h1>Reportes</h1>
        @if (summary(); as s) {
          <p class="muted dash-sub">Del {{ date(s.from) }} al {{ date(s.to) }}</p>
        }
      </div>
      <div class="segmented" role="group" aria-label="Atajos de período">
        <button type="button" (click)="quickRange(1)">Hoy</button>
        <button type="button" (click)="quickRange(7)">7 días</button>
        <button type="button" (click)="quickRange(30)">30 días</button>
      </div>
    </header>

    <form class="card filters" [formGroup]="form" (ngSubmit)="apply()" novalidate>
      <div class="field">
        <label for="from">Desde</label>
        <input id="from" class="input" type="date" formControlName="from" />
      </div>
      <div class="field">
        <label for="to">Hasta</label>
        <input id="to" class="input" type="date" formControlName="to" />
      </div>
      <div class="field">
        <label for="type">Tipo</label>
        <select id="type" class="input" formControlName="type">
          <option value="">Todos</option>
          @for (t of types; track t.value) {
            <option [value]="t.value">{{ t.label }}</option>
          }
        </select>
      </div>
      <div class="field">
        <label for="plate">Patente</label>
        <input id="plate" class="input" type="search" formControlName="plate" autocomplete="off" placeholder="AB123" />
      </div>
      <div class="field filters-submit">
        <button type="submit" class="btn btn-primary">Aplicar</button>
      </div>
    </form>

    @if (error(); as message) {
      <div class="alert alert-danger" role="alert">{{ message }}</div>
    }

    @if (summary(); as s) {
      <section class="kpi-grid" aria-label="Resumen del período">
        <article class="card kpi">
          <span class="kpi-label">Salidas cobradas</span>
          <span class="kpi-value num">{{ int(s.sessions) }}</span>
        </article>
        <article class="card kpi">
          <span class="kpi-label">Ganancia</span>
          <span class="kpi-value num">{{ money(s.totalRevenue) }}</span>
        </article>
        <article class="card kpi">
          <span class="kpi-label">Permanencia promedio</span>
          <span class="kpi-value num">{{ minutes(s.averageStayMinutes) }}</span>
        </article>
      </section>

      <section class="dash-grid">
        <article class="card chart-card span-2">
          <h2>Ganancia por día</h2>
          <p class="muted chart-sub">Se cuenta el día en que sale el vehículo. Los filtros de tipo y patente no afectan este resumen.</p>
          @if (daily(); as c) {
            <app-chart kind="bar" format="money" ariaLabel="Ganancia por día" [labels]="c.labels" [series]="c.series" />
          }
        </article>

        <article class="card chart-card">
          <h2>Por tipo de vehículo</h2>
          <p class="muted chart-sub">Mismo período.</p>
          <ul class="type-list">
            @for (t of s.byVehicleType; track t.vehicleType) {
              <li>
                <span>{{ t.label }} <small class="muted">· {{ int(t.sessions) }}</small></span>
                <strong class="num">{{ money(t.revenue) }}</strong>
              </li>
            }
          </ul>
        </article>
      </section>
    }

    <section class="card list-card" aria-labelledby="rows-title">
      <div class="list-head">
        <h2 id="rows-title">Salidas</h2>
        @if (rows(); as r) {
          <span class="muted">{{ int(r.totalItems) }} {{ r.totalItems === 1 ? 'resultado' : 'resultados' }}</span>
        }
      </div>

      @if (loadingRows() && !rows()) {
        <div class="empty-state"><span class="spinner"></span></div>
      } @else if (rows(); as r) {
        @if (r.items.length === 0) {
          <p class="empty-state">No hay salidas con esos filtros.</p>
        } @else {
          <div class="table-wrap">
            <table class="table">
              <thead>
                <tr>
                  <th>Patente</th>
                  <th>Tipo</th>
                  <th>Ingreso</th>
                  <th>Salida</th>
                  <th>Permanencia</th>
                  <th class="right">Importe</th>
                  <th><span class="sr-only">Acciones</span></th>
                </tr>
              </thead>
              <tbody>
                @for (row of r.items; track row.id) {
                  <tr>
                    <td><span class="plate">{{ row.plate }}</span></td>
                    <td>{{ row.vehicleTypeLabel }}</td>
                    <td class="num">{{ dateTime(row.entryTime) }}</td>
                    <td class="num">{{ dateTime(row.exitTime) }}</td>
                    <td class="num">{{ row.stayText }}</td>
                    <td class="right num">
                      @if (row.amount === 0) {
                        <span class="badge badge-success">Sin cargo</span>
                      } @else {
                        <strong>{{ money(row.amount) }}</strong>
                      }
                    </td>
                    <td class="right">
                      <button type="button" class="btn btn-sm" (click)="reprint(row)" [disabled]="print.busy()">
                        Comprobante
                      </button>
                    </td>
                  </tr>
                }
              </tbody>
            </table>
          </div>

          <nav class="pager" aria-label="Paginación">
            <button type="button" class="btn btn-sm" (click)="goTo(r.page - 1)" [disabled]="r.page === 0 || loadingRows()">
              Anterior
            </button>
            <span class="muted">Página {{ r.page + 1 }} de {{ r.totalPages }}</span>
            <button
              type="button"
              class="btn btn-sm"
              (click)="goTo(r.page + 1)"
              [disabled]="r.page + 1 >= r.totalPages || loadingRows()"
            >
              Siguiente
            </button>
          </nav>
        }
      }
    </section>
  `,
})
export class ReportsPage {
  private readonly api = inject(ReportsApi);
  private readonly fb = inject(NonNullableFormBuilder);
  protected readonly print = inject(PrintService);

  protected readonly types = VEHICLE_TYPES;
  protected readonly money = formatMoney;
  protected readonly int = formatInt;
  protected readonly date = formatDate;
  protected readonly dateTime = formatDateTime;
  protected readonly minutes = formatMinutes;

  protected readonly form = this.fb.group({
    from: [addDaysIso(todayIso(), -29), [Validators.required]],
    to: [todayIso(), [Validators.required]],
    type: [''],
    plate: [''],
  });

  protected readonly summary = signal<RevenueSummary | null>(null);
  protected readonly rows = signal<SessionReportPage | null>(null);
  protected readonly loadingRows = signal(false);
  protected readonly error = signal<string | null>(null);

  private readonly applied = signal<Filters>(this.form.getRawValue());
  private readonly page = signal(0);
  private summarySub?: Subscription;
  private rowsSub?: Subscription;

  protected readonly daily = computed<{ labels: string[]; series: ChartSeries[] } | null>(() => {
    const s = this.summary();
    return s
      ? {
          labels: s.daily.map((d) => formatDay(d.date)),
          series: [{ label: 'Ganancia', data: s.daily.map((d) => d.revenue), color: 'primary' }],
        }
      : null;
  });

  constructor() {
    this.loadSummary();
    this.loadRows();
  }

  protected apply(): void {
    const value = this.form.getRawValue();
    if (!value.from || !value.to) {
      this.error.set('Completá las fechas "desde" y "hasta".');
      return;
    }
    if (value.from > value.to) {
      this.error.set('La fecha "desde" no puede ser posterior a "hasta".');
      return;
    }
    this.applied.set(value);
    this.page.set(0);
    this.loadSummary();
    this.loadRows();
  }

  protected quickRange(days: number): void {
    const today = todayIso();
    this.form.patchValue({ from: addDaysIso(today, -(days - 1)), to: today });
    this.apply();
  }

  protected goTo(page: number): void {
    this.page.set(Math.max(0, page));
    this.loadRows();
  }

  protected reprint(row: SessionReportRow): void {
    void this.print.printPayment(row.id);
  }

  private loadSummary(): void {
    this.summarySub?.unsubscribe();
    const { from, to } = this.applied();
    this.summarySub = this.api.summary(from, to).subscribe({
      next: (s) => {
        this.summary.set(s);
        this.error.set(null);
      },
      error: (err: unknown) => this.error.set(apiErrorMessage(err, 'No se pudo cargar el resumen.')),
    });
  }

  private loadRows(): void {
    this.rowsSub?.unsubscribe();
    this.loadingRows.set(true);
    const f = this.applied();
    this.rowsSub = this.api
      .sessions({ from: f.from, to: f.to, type: f.type, plate: f.plate, page: this.page(), size: PAGE_SIZE })
      .subscribe({
        next: (r) => {
          this.rows.set(r);
          this.loadingRows.set(false);
          this.error.set(null);
        },
        error: (err: unknown) => {
          this.error.set(apiErrorMessage(err, 'No se pudo cargar el listado.'));
          this.loadingRows.set(false);
        },
      });
  }
}
