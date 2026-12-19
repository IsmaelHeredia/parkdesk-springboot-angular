import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { Profile } from '../../../core/models/auth.model';

@Injectable({ providedIn: 'root' })
export class ProfileApi {
  private readonly http = inject(HttpClient);

  changeUsername(currentPassword: string, newUsername: string): Observable<Profile> {
    return this.http.put<Profile>('/api/profile/username', { currentPassword, newUsername });
  }

  uploadAvatar(file: File): Observable<Profile> {
    const body = new FormData();
    body.append('file', file);
    return this.http.put<Profile>('/api/profile/avatar', body);
  }

  removeAvatar(): Observable<Profile> {
    return this.http.delete<Profile>('/api/profile/avatar');
  }
}
