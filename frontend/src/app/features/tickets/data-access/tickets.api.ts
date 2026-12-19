import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { EntryTicket, PaymentTicket } from './ticket.model';

@Injectable({ providedIn: 'root' })
export class TicketsApi {
  private readonly http = inject(HttpClient);

  entry(sessionId: string): Observable<EntryTicket> {
    return this.http.get<EntryTicket>(`/api/tickets/${encodeURIComponent(sessionId)}/entry`);
  }

  payment(sessionId: string): Observable<PaymentTicket> {
    return this.http.get<PaymentTicket>(`/api/tickets/${encodeURIComponent(sessionId)}/payment`);
  }
}
