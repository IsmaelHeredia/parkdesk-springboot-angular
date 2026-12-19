import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { DashboardView } from './dashboard.model';

@Injectable({ providedIn: 'root' })
export class DashboardApi {
  private readonly http = inject(HttpClient);

  get(days: number): Observable<DashboardView> {
    return this.http.get<DashboardView>('/api/dashboard', { params: { days } });
  }
}
