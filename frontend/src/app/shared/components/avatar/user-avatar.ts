import { ChangeDetectionStrategy, Component, computed, inject, input } from '@angular/core';
import { AuthService } from '../../../core/auth/auth.service';
import { AvatarService } from '../../../core/auth/avatar.service';

@Component({
  selector: 'app-avatar',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <span
      class="avatar"
      [style.width.px]="size()"
      [style.height.px]="size()"
      [style.font-size.px]="size() * 0.42"
    >
      @if (avatar.url(); as src) {
        <img [src]="src" alt="" />
      } @else {
        {{ initial() }}
      }
    </span>
  `,
})
export class UserAvatar {
  protected readonly avatar = inject(AvatarService);
  private readonly auth = inject(AuthService);

  readonly size = input(32);

  protected readonly initial = computed(() => (this.auth.profile()?.username ?? '?').charAt(0).toUpperCase());
}
