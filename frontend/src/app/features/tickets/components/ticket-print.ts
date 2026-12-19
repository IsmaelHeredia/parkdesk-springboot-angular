import { NgTemplateOutlet } from '@angular/common';
import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { formatDateTime, formatMoney } from '../../../shared/utils/format';
import { BusinessProfile } from '../data-access/ticket.model';
import { PrintService } from '../data-access/print.service';

@Component({
  selector: 'app-ticket-print',
  imports: [NgTemplateOutlet],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="print-area">
      @if (print.entry(); as t) {
        <article class="ticket">
          <ng-container [ngTemplateOutlet]="head" [ngTemplateOutletContext]="{ $implicit: t.business }" />
          <h2 class="t-title">Comprobante de ingreso</h2>
          <p class="t-number">N° {{ t.ticketNumber }}</p>
          <p class="t-plate">{{ t.plate }}</p>
          <div class="t-row"><span>Vehículo</span><strong>{{ t.vehicleTypeLabel }}</strong></div>
          <div class="t-row"><span>Ingreso</span><strong>{{ dateTime(t.entryTime) }}</strong></div>
          <ng-container [ngTemplateOutlet]="foot" [ngTemplateOutletContext]="{ $implicit: t.business }" />
        </article>
      }

      @if (print.payment(); as t) {
        <article class="ticket">
          <ng-container [ngTemplateOutlet]="head" [ngTemplateOutletContext]="{ $implicit: t.business }" />
          <h2 class="t-title">Comprobante de pago</h2>
          <p class="t-number">N° {{ t.ticketNumber }}</p>
          <p class="t-plate">{{ t.plate }}</p>
          <div class="t-row"><span>Vehículo</span><strong>{{ t.vehicleTypeLabel }}</strong></div>
          <div class="t-row"><span>Ingreso</span><strong>{{ dateTime(t.entryTime) }}</strong></div>
          <div class="t-row"><span>Salida</span><strong>{{ dateTime(t.exitTime) }}</strong></div>
          <div class="t-row"><span>Permanencia</span><strong>{{ t.stayText }}</strong></div>
          <p class="t-total"><span>TOTAL</span><strong>{{ money(t.total) }}</strong></p>
          <ng-container [ngTemplateOutlet]="foot" [ngTemplateOutletContext]="{ $implicit: t.business }" />
        </article>
      }
    </div>

    <ng-template #head let-b>
      <header class="t-head">
        <strong class="t-name">{{ b.name }}</strong>
        @if (b.address) {
          <span>{{ b.address }}</span>
        }
        @if (b.taxId) {
          <span>CUIT: {{ b.taxId }}</span>
        }
        @if (b.phone) {
          <span>Tel: {{ b.phone }}</span>
        }
      </header>
    </ng-template>

    <ng-template #foot let-b>
      @if (b.footerNote) {
        <p class="t-foot">{{ b.footerNote }}</p>
      }
    </ng-template>
  `,
})
export class TicketPrint {
  protected readonly print = inject(PrintService);

  protected readonly dateTime = formatDateTime;
  protected readonly money = formatMoney;
}
