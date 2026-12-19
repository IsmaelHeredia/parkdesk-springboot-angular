import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import { UserAvatar } from '../../shared/components/avatar/user-avatar';
import { Icon, IconName } from '../../shared/components/icon/icon';
import { ThemeToggle } from '../../shared/components/theme-toggle/theme-toggle';
import { AboutDialog } from '../dialogs/about-dialog';
import { HelpDialog } from '../dialogs/help-dialog';

interface NavItem {
  path: string;
  label: string;
  icon: IconName;
}

@Component({
  selector: 'app-shell',
  imports: [RouterOutlet, RouterLink, RouterLinkActive, Icon, ThemeToggle, UserAvatar, HelpDialog, AboutDialog],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="shell">
      <aside class="sidebar" [class.open]="navOpen()">
        <a class="brand" routerLink="/panel" (click)="navOpen.set(false)">
          <span class="brand-mark"><app-icon name="car" [size]="20" /></span>
          <span>ParkDesk</span>
        </a>

        <nav class="nav" aria-label="Principal">
          @for (item of items; track item.path) {
            <a class="nav-link" [routerLink]="item.path" routerLinkActive="active" (click)="navOpen.set(false)">
              <app-icon [name]="item.icon" />
              {{ item.label }}
            </a>
          }
        </nav>
      </aside>

      @if (navOpen()) {
        <div class="backdrop" (click)="navOpen.set(false)"></div>
      }

      <div class="main">
        <header class="topbar">
          <button type="button" class="btn btn-ghost btn-icon menu-btn" (click)="navOpen.set(true)" aria-label="Abrir menú">
            <app-icon name="menu" />
          </button>
          <span class="spacer"></span>

          <button type="button" class="btn btn-ghost btn-icon" (click)="helpOpen.set(true)" aria-label="Ayuda" title="Ayuda">
            <app-icon name="help" />
          </button>
          <button type="button" class="btn btn-ghost btn-icon" (click)="aboutOpen.set(true)" aria-label="Acerca de" title="Acerca de">
            <app-icon name="info" />
          </button>
          <app-theme-toggle />

          <a class="user-chip" routerLink="/perfil" title="Mi perfil">
            <app-avatar [size]="32" />
            <span class="user-name">{{ username() }}</span>
          </a>
          <button type="button" class="btn btn-ghost btn-icon" (click)="auth.logout()" aria-label="Cerrar sesión" title="Cerrar sesión">
            <app-icon name="logout" />
          </button>
        </header>

        <main class="content">
          <router-outlet />
        </main>
      </div>
    </div>

    @if (helpOpen()) {
      <app-help-dialog (closed)="helpOpen.set(false)" />
    }
    @if (aboutOpen()) {
      <app-about-dialog (closed)="aboutOpen.set(false)" />
    }
  `,
})
export class Shell {
  protected readonly auth = inject(AuthService);

  protected readonly navOpen = signal(false);
  protected readonly helpOpen = signal(false);
  protected readonly aboutOpen = signal(false);
  protected readonly username = computed(() => this.auth.profile()?.username ?? '');

  protected readonly items: NavItem[] = [
    { path: '/panel', label: 'Panel', icon: 'dashboard' },
    { path: '/estacionamiento', label: 'Estacionamiento', icon: 'car' },
    { path: '/reportes', label: 'Reportes', icon: 'chart' },
    { path: '/tarifas', label: 'Tarifas', icon: 'tag' },
    { path: '/local', label: 'Mi local', icon: 'store' },
    { path: '/perfil', label: 'Perfil', icon: 'user' },
  ];
}
