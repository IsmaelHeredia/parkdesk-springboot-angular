import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  effect,
  ElementRef,
  inject,
  input,
  NgZone,
  untracked,
  viewChild,
} from '@angular/core';
import {
  ArcElement,
  BarController,
  BarElement,
  CategoryScale,
  Chart,
  ChartConfiguration,
  ChartDataset,
  DoughnutController,
  Filler,
  Legend,
  LinearScale,
  LineController,
  LineElement,
  PointElement,
  Tooltip,
} from 'chart.js';
import { ThemeService } from '../../../core/services/theme.service';
import { formatInt, formatMoney, formatMoneyCompact } from '../../utils/format';

Chart.register(
  BarController, BarElement, LineController, LineElement, PointElement,
  DoughnutController, ArcElement, CategoryScale, LinearScale, Tooltip, Legend, Filler,
);

export type ColorToken = 'primary' | 'success' | 'danger' | 'warning' | 'info' | 'purple' | 'aqua' | 'orange';

export type ChartKind = 'bar' | 'line' | 'doughnut';
export type ChartFormat = 'money' | 'int';

export interface ChartSeries {
  label: string;
  data: number[];
  color: ColorToken | ColorToken[];
}

function withAlpha(hex: string, alpha: number): string {
  const m = /^#([0-9a-f]{6})$/i.exec(hex);
  if (!m) {
    return hex;
  }
  const n = parseInt(m[1], 16);
  return `rgba(${(n >> 16) & 255}, ${(n >> 8) & 255}, ${n & 255}, ${alpha})`;
}

@Component({
  selector: 'app-chart',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="chart-box">
      <canvas #canvas role="img" [attr.aria-label]="ariaLabel()"></canvas>
    </div>
  `,
})
export class ChartComponent {
  readonly kind = input.required<ChartKind>();
  readonly labels = input.required<string[]>();
  readonly series = input.required<ChartSeries[]>();
  readonly format = input<ChartFormat>('int');
  readonly ariaLabel = input('Gráfico');

  private readonly canvasRef = viewChild<ElementRef<HTMLCanvasElement>>('canvas');
  private readonly theme = inject(ThemeService);
  private readonly zone = inject(NgZone);
  private chart?: Chart;

  constructor() {
    effect(() => {
      void this.theme.theme();
      const canvas = this.canvasRef()?.nativeElement;
      const kind = this.kind();
      const labels = this.labels();
      const series = this.series();
      const format = this.format();
      if (!canvas) {
        return;
      }
      untracked(() => this.zone.runOutsideAngular(() => this.render(canvas, kind, labels, series, format)));
    });

    inject(DestroyRef).onDestroy(() => this.chart?.destroy());
  }

  private render(
    canvas: HTMLCanvasElement,
    kind: ChartKind,
    labels: string[],
    series: ChartSeries[],
    format: ChartFormat,
  ): void {
    this.chart?.destroy();

    const css = getComputedStyle(document.documentElement);
    const color = (name: string): string => css.getPropertyValue(`--${name}`).trim();
    const muted = color('text-muted');
    const gridColor = color('border');
    const fmt = format === 'money' ? formatMoney : formatInt;
    const tickFmt = format === 'money' ? formatMoneyCompact : formatInt;

    const datasets = series.map((s) => {
      const tokens = Array.isArray(s.color) ? s.color : [s.color];
      const colors = tokens.map(color);
      if (kind === 'doughnut') {
        return { label: s.label, data: s.data, backgroundColor: colors, borderColor: color('surface'), borderWidth: 2 };
      }
      if (kind === 'line') {
        return {
          label: s.label, data: s.data, borderColor: colors[0], backgroundColor: withAlpha(colors[0], 0.18),
          borderWidth: 2, tension: 0.3, fill: true, pointRadius: 3,
        };
      }
      return {
        label: s.label, data: s.data, backgroundColor: Array.isArray(s.color) ? colors : colors[0],
        borderRadius: 4, maxBarThickness: 48,
      };
    }) as ChartDataset[];

    const config: ChartConfiguration = {
      type: kind,
      data: { labels, datasets },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        animation: { duration: 400 },
        color: muted,
        font: { family: css.getPropertyValue('--font-sans').trim() },
        ...(kind === 'doughnut' ? { cutout: '62%' } : {}),
        plugins: {
          legend: {
            display: kind === 'doughnut' || series.length > 1,
            position: 'bottom',
            labels: { color: muted, usePointStyle: true, boxWidth: 8, padding: 14 },
          },
          tooltip: {
            backgroundColor: color('surface-3'),
            titleColor: color('text-strong'),
            bodyColor: color('text'),
            borderColor: color('border-strong'),
            borderWidth: 1,
            padding: 10,
            callbacks: {
              label: (ctx) => {
                const value = fmt(Number(ctx.raw));
                return kind === 'doughnut' ? `${ctx.label}: ${value}` : `${ctx.dataset.label}: ${value}`;
              },
            },
          },
        },
        ...(kind === 'doughnut'
          ? {}
          : {
              scales: {
                x: {
                  grid: { display: false },
                  border: { color: gridColor },
                  ticks: { color: muted, maxRotation: 0, autoSkip: true },
                },
                y: {
                  beginAtZero: true,
                  grid: { color: gridColor },
                  border: { display: false },
                  ticks: { color: muted, precision: 0, callback: (v) => tickFmt(Number(v)) },
                },
              },
            }),
      },
    };

    this.chart = new Chart(canvas, config);
  }
}
