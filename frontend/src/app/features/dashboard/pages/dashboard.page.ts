import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed, toObservable } from '@angular/core/rxjs-interop';
import { catchError, EMPTY, merge, Subject, switchMap, timer } from 'rxjs';
import { ChartComponent, ChartSeries, ColorToken } from '../../../shared/components/chart/chart';
import { apiErrorMessage } from '../../../shared/utils/api-error';
import { formatDate, formatDay, formatInt, formatMoney, formatTime } from '../../../shared/utils/format';
import { DashboardApi } from '../data-access/dashboard.api';
import { DashboardView, VehicleType } from '../data-access/dashboard.model';

interface ChartData {
  labels: string[];
  series: ChartSeries[];
}

const REFRESH_MS = 60_000;

const TYPE_COLOR: Record<VehicleType, ColorToken> = {
  MOTORCYCLE: 'aqua',
  CAR: 'primary',
  PICKUP: 'warning',
  VAN: 'info',
  TRUCK: 'purple',
};

@Component({
  selector: 'app-dashboard-page',
  imports: [ChartComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <header class="page-header">
      <div>
        <h1>Panel</h1>
        @if (data(); as d) {
          <p class="muted dash-sub">Hoy, {{ date(d.today.date) }} · actualizado a las {{ time(d.generatedAt) }}</p>
        }
      </div>

      <div class="toolbar">
        <div class="segmented" role="group" aria-label="Período">
          @for (p of periods; track p) {
            <button type="button" [class.active]="days() === p" [attr.aria-pressed]="days() === p" (click)="setDays(p)">
              {{ p }} días
            </button>
          }
        </div>
        <button type="button" class="btn btn-sm" (click)="reload()" [disabled]="loading()">
          @if (loading()) {
            <span class="spinner"></span>
          }
          Actualizar
        </button>
      </div>
    </header>

    @if (error(); as message) {
      <div class="alert alert-danger" role="alert">{{ message }}</div>
    }

    @if (data(); as d) {
      <section class="kpi-grid" aria-label="Resumen">
        <article class="card kpi">
          <span class="kpi-label">Vehículos adentro</span>
          <span class="kpi-value num">
            {{ int(d.occupancy.parked) }}<small class="muted"> / {{ int(d.occupancy.capacity) }}</small>
          </span>
          <div
            class="progress"
            role="progressbar"
            aria-label="Ocupación"
            [attr.aria-valuenow]="d.occupancy.percent"
            aria-valuemin="0"
            aria-valuemax="100"
          >
            <div class="progress-bar" [class]="'progress-bar ' + level()" [style.width.%]="clamp(d.occupancy.percent)"></div>
          </div>
          <span class="kpi-sub">{{ d.occupancy.percent }}% ocupado · {{ int(d.occupancy.available) }} lugares libres</span>
        </article>

        <article class="card kpi">
          <span class="kpi-label">Ingresos de hoy</span>
          <span class="kpi-value num">{{ int(d.today.entries) }}</span>
          <span class="kpi-sub">Salidas de hoy: {{ int(d.today.exits) }}</span>
        </article>

        <article class="card kpi">
          <span class="kpi-label">Ganancia de hoy</span>
          <span class="kpi-value num">{{ money(d.today.revenue) }}</span>
          <span class="kpi-sub">Según las salidas cobradas</span>
        </article>

        <article class="card kpi">
          <span class="kpi-label">Últimos {{ d.days }} días</span>
          <span class="kpi-value num">{{ money(d.periodRevenue) }}</span>
          <span class="kpi-sub">Ganancia acumulada del período</span>
        </article>
      </section>

      <section class="dash-grid">
        <article class="card chart-card span-2">
          <h2>Ganancia por día</h2>
          <p class="muted chart-sub">Se cuenta el día en que sale el vehículo.</p>
          @if (daily(); as c) {
            <app-chart kind="bar" format="money" ariaLabel="Ganancia por día" [labels]="c.labels" [series]="c.series" />
          }
        </article>

        <article class="card chart-card">
          <h2>Ganancia por tipo</h2>
          <p class="muted chart-sub">Últimos {{ d.days }} días.</p>
          @if (byType(); as c) {
            <app-chart kind="doughnut" format="money" ariaLabel="Ganancia por tipo de vehículo" [labels]="c.labels" [series]="c.series" />
          } @else {
            <p class="empty-state">Todavía no hay ganancias en este período.</p>
          }
        </article>

        <article class="card chart-card span-2">
          <h2>Horas pico</h2>
          <p class="muted chart-sub">
            Ingresos por hora, últimos {{ d.days }} días.
            @if (d.peakHour !== null) {
              Hora pico: <strong>{{ hour(d.peakHour) }}:00</strong>.
            }
          </p>
          @if (peaks(); as c) {
            <app-chart kind="bar" format="int" ariaLabel="Ingresos por hora del día" [labels]="c.labels" [series]="c.series" />
          } @else {
            <p class="empty-state">Todavía no hay ingresos en este período.</p>
          }
        </article>

        <article class="card chart-card">
          <h2>Ocupación por tipo</h2>
          <p class="muted chart-sub">Vehículos adentro ahora.</p>
          <ul class="type-list">
            @for (t of d.occupancy.byType; track t.vehicleType) {
              <li>
                <span>{{ t.label }}</span>
                <strong class="num">{{ int(t.count) }}</strong>
              </li>
            }
          </ul>
        </article>
      </section>
    } @else if (loading()) {
      <div class="empty-state"><span class="spinner"></span></div>
    }
  `,
})
export class DashboardPage {
  private readonly api = inject(DashboardApi);

  protected readonly periods = [7, 14, 30];
  protected readonly days = signal(7);
  protected readonly data = signal<DashboardView | null>(null);
  protected readonly loading = signal(true);
  protected readonly error = signal<string | null>(null);

  protected readonly money = formatMoney;
  protected readonly int = formatInt;
  protected readonly date = formatDate;
  protected readonly time = formatTime;

  private readonly manualRefresh = new Subject<void>();

  protected readonly level = computed(() => {
    const percent = this.data()?.occupancy.percent ?? 0;
    return percent >= 90 ? 'danger' : percent >= 70 ? 'warning' : 'success';
  });

  protected readonly daily = computed<ChartData | null>(() => {
    const d = this.data();
    return d
      ? {
          labels: d.dailyRevenue.map((x) => formatDay(x.date)),
          series: [{ label: 'Ganancia', data: d.dailyRevenue.map((x) => x.revenue), color: 'primary' }],
        }
      : null;
  });

  protected readonly byType = computed<ChartData | null>(() => {
    const items = (this.data()?.revenueByType ?? []).filter((t) => t.revenue > 0);
    return items.length === 0
      ? null
      : {
          labels: items.map((t) => t.label),
          series: [{ label: 'Ganancia', data: items.map((t) => t.revenue), color: items.map((t) => TYPE_COLOR[t.vehicleType]) }],
        };
  });

  protected readonly peaks = computed<ChartData | null>(() => {
    const d = this.data();
    if (!d || d.peakHour === null) {
      return null;
    }
    return {
      labels: d.peakHours.map((h) => this.hour(h.hour)),
      series: [
        {
          label: 'Ingresos',
          data: d.peakHours.map((h) => h.entries),
          color: d.peakHours.map((h): ColorToken => (h.hour === d.peakHour ? 'primary' : 'info')),
        },
      ],
    };
  });

  constructor() {
    toObservable(this.days)
      .pipe(
        switchMap((days) =>
          merge(timer(0, REFRESH_MS), this.manualRefresh).pipe(
            switchMap(() =>
              this.api.get(days).pipe(
                catchError((err: unknown) => {
                  this.error.set(apiErrorMessage(err, 'No se pudo cargar el panel.'));
                  this.loading.set(false);
                  return EMPTY;
                }),
              ),
            ),
          ),
        ),
        takeUntilDestroyed(),
      )
      .subscribe((view) => {
        this.data.set(view);
        this.error.set(null);
        this.loading.set(false);
      });
  }

  protected setDays(days: number): void {
    if (days !== this.days()) {
      this.loading.set(true);
      this.days.set(days);
    }
  }

  protected reload(): void {
    this.loading.set(true);
    this.manualRefresh.next();
  }

  protected clamp(percent: number): number {
    return Math.min(100, Math.max(0, percent));
  }

  protected hour(h: number): string {
    return String(h).padStart(2, '0');
  }
}
