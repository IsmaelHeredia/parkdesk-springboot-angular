import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { TariffPolicy, UpdateTariffRequest } from './tariffs.model';

@Injectable({ providedIn: 'root' })
export class TariffsApi {
  private readonly http = inject(HttpClient);

  get(): Observable<TariffPolicy> {
    return this.http.get<TariffPolicy>('/api/tariffs');
  }

  update(request: UpdateTariffRequest): Observable<TariffPolicy> {
    return this.http.put<TariffPolicy>('/api/tariffs', request);
  }

  reset(): Observable<TariffPolicy> {
    return this.http.post<TariffPolicy>('/api/tariffs/reset', {});
  }
}
