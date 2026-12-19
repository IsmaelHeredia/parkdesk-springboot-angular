import { ApplicationRef, inject, Injectable, signal } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { ToastService } from '../../../core/services/toast.service';
import { apiErrorMessage } from '../../../shared/utils/api-error';
import { EntryTicket, PaymentTicket } from './ticket.model';
import { TicketsApi } from './tickets.api';

@Injectable({ providedIn: 'root' })
export class PrintService {
  private readonly api = inject(TicketsApi);
  private readonly toast = inject(ToastService);
  private readonly appRef = inject(ApplicationRef);

  readonly entry = signal<EntryTicket | null>(null);
  readonly payment = signal<PaymentTicket | null>(null);
  readonly busy = signal(false);

  printEntry(sessionId: string): Promise<void> {
    return this.run(async () => {
      const ticket = await firstValueFrom(this.api.entry(sessionId));
      this.payment.set(null);
      this.entry.set(ticket);
    });
  }

  printPayment(sessionId: string): Promise<void> {
    return this.run(async () => {
      const ticket = await firstValueFrom(this.api.payment(sessionId));
      this.entry.set(null);
      this.payment.set(ticket);
    });
  }

  private async run(prepare: () => Promise<void>): Promise<void> {
    if (this.busy()) {
      return;
    }
    this.busy.set(true);
    try {
      await prepare();
      this.appRef.tick();
      window.addEventListener('afterprint', () => this.clear(), { once: true });
      window.print();
    } catch (error) {
      this.clear();
      this.toast.error(apiErrorMessage(error, 'No se pudo preparar el ticket.'));
    } finally {
      this.busy.set(false);
    }
  }

  private clear(): void {
    this.entry.set(null);
    this.payment.set(null);
  }
}
