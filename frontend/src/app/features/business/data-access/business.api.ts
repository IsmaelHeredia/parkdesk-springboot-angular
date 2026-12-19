import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { BusinessProfile } from '../../tickets/data-access/ticket.model';

@Injectable({ providedIn: 'root' })
export class BusinessApi {
  private readonly http = inject(HttpClient);

  get(): Observable<BusinessProfile> {
    return this.http.get<BusinessProfile>('/api/settings/business');
  }

  update(profile: BusinessProfile): Observable<BusinessProfile> {
    return this.http.put<BusinessProfile>('/api/settings/business', profile);
  }
}
