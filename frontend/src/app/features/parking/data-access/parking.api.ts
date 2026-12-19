import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { VehicleTypeOption } from '../../../core/models/vehicle.model';
import { CheckInRequest, ParkingSession } from './parking.model';

@Injectable({ providedIn: 'root' })
export class ParkingApi {
  private readonly http = inject(HttpClient);

  vehicleTypes(): Observable<VehicleTypeOption[]> {
    return this.http.get<VehicleTypeOption[]>('/api/parking/vehicle-types');
  }

  active(): Observable<ParkingSession[]> {
    return this.http.get<ParkingSession[]>('/api/parking/sessions/active');
  }

  checkIn(request: CheckInRequest): Observable<ParkingSession> {
    return this.http.post<ParkingSession>('/api/parking/sessions', request);
  }

  checkOut(id: string): Observable<ParkingSession> {
    return this.http.post<ParkingSession>(`/api/parking/sessions/${encodeURIComponent(id)}/check-out`, {});
  }

  cancel(id: string): Observable<ParkingSession> {
    return this.http.post<ParkingSession>(`/api/parking/sessions/${encodeURIComponent(id)}/cancel`, {});
  }
}
