import { ChangeDetectionStrategy, Component, output } from '@angular/core';
import { Modal } from '../../shared/components/modal/modal';
import { Icon } from '../../shared/components/icon/icon';

@Component({
  selector: 'app-about-dialog',
  imports: [Modal, Icon],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <app-modal heading="Acerca de" (closed)="closed.emit()">
      <div class="about-head">
        <span class="brand-mark"><app-icon name="car" [size]="22" /></span>
        <div>
          <strong class="about-name">ParkDesk</strong>
          <p class="muted about-tagline">Ingresos, salidas, cobros y reportes</p>
        </div>
      </div>

      <dl class="about-grid">
        <div>
          <dt>Versión</dt>
          <dd>1.0</dd>
        </div>
        <div>
          <dt>Autor</dt>
          <dd>Ismael Heredia</dd>
        </div>
      </dl>

      <div class="about-block">
        <h3>Descripción</h3>
        <p class="muted">
          Una herramienta para llevar un estacionamiento sin vueltas: registra los ingresos, calcula el cobro con
          tolerancia y redondeo configurables, imprime los comprobantes y te muestra reportes y gráficos de la
          actividad.
        </p>
      </div>

      <div class="about-block">
        <h3>Tecnología</h3>
        <p class="muted">Java 21 y Spring Boot en el servidor, PostgreSQL como base de datos y Angular en la interfaz. Se ejecuta con Docker.</p>
      </div>

      <div class="modal-actions">
        <button type="button" class="btn btn-primary" (click)="closed.emit()">Cerrar</button>
      </div>
    </app-modal>
  `,
})
export class AboutDialog {
  readonly closed = output<void>();
}
