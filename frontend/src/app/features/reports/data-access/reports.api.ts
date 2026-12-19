import { HttpClient, HttpParams } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { RevenueSummary, SessionQuery, SessionReportPage } from './reports.model';

@Injectable({ providedIn: 'root' })
export class ReportsApi {
  private readonly http = inject(HttpClient);

  sessions(q: SessionQuery): Observable<SessionReportPage> {
    let params = new HttpParams().set('from', q.from).set('to', q.to).set('page', q.page).set('size', q.size);
    if (q.type) {
      params = params.set('type', q.type);
    }
    if (q.plate.trim()) {
      params = params.set('plate', q.plate.trim());
    }
    return this.http.get<SessionReportPage>('/api/reports/sessions', { params });
  }

  summary(from: string, to: string): Observable<RevenueSummary> {
    return this.http.get<RevenueSummary>('/api/reports/summary', { params: { from, to } });
  }
}
