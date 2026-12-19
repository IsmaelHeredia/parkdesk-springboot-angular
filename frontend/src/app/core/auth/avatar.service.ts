import { HttpClient } from '@angular/common/http';
import { inject, Injectable, signal } from '@angular/core';
import { DomSanitizer, SafeUrl } from '@angular/platform-browser';
import { Subscription } from 'rxjs';
import { Profile } from '../models/auth.model';

@Injectable({ providedIn: 'root' })
export class AvatarService {
  private readonly http = inject(HttpClient);
  private readonly sanitizer = inject(DomSanitizer);

  readonly url = signal<SafeUrl | null>(null);

  private objectUrl: string | null = null;
  private loadedVersion: number | null = null;
  private request?: Subscription;

  sync(profile: Profile | null): void {
    if (!profile || !profile.hasAvatar) {
      this.reset();
      return;
    }
    if (profile.avatarVersion === this.loadedVersion) {
      return;
    }
    this.loadedVersion = profile.avatarVersion;
    this.request?.unsubscribe();
    this.request = this.http.get('/api/profile/avatar', { responseType: 'blob' }).subscribe({
      next: (blob) => this.show(blob),
      error: () => this.reset(),
    });
  }

  private show(blob: Blob): void {
    this.revoke();
    this.objectUrl = URL.createObjectURL(blob);
    this.url.set(this.sanitizer.bypassSecurityTrustUrl(this.objectUrl));
  }

  private reset(): void {
    this.request?.unsubscribe();
    this.revoke();
    this.url.set(null);
    this.loadedVersion = null;
  }

  private revoke(): void {
    if (this.objectUrl) {
      URL.revokeObjectURL(this.objectUrl);
      this.objectUrl = null;
    }
  }
}
