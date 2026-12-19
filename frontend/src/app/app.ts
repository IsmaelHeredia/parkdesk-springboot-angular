import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { ThemeService } from './core/services/theme.service';
import { TicketPrint } from './features/tickets/components/ticket-print';
import { ToastHost } from './shared/components/toast-host/toast-host';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, ToastHost, TicketPrint],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="app-screen">
      <router-outlet />
      <app-toast-host />
    </div>
    <app-ticket-print />
  `,
})
export class App {
  protected readonly theme = inject(ThemeService);
}
