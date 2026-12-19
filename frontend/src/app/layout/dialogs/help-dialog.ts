import { ChangeDetectionStrategy, Component, output } from '@angular/core';
import { Modal } from '../../shared/components/modal/modal';

@Component({
  selector: 'app-help-dialog',
  imports: [Modal],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <app-modal heading="Ayuda" [wide]="true" (closed)="closed.emit()">
      <div class="help">
        <section>
          <h3>Registrar un ingreso</h3>
          <ul>
            <li>En <strong>Estacionamiento</strong>, escribí la patente, elegí el tipo de vehículo y tocá <em>Registrar ingreso</em>. La fecha y la hora las pone el sistema.</li>
            <li>Acepta patentes argentinas (<code>ABC123</code>, <code>AB123CD</code>, y las de moto). Si el vehículo es de otro país, tildá <em>Patente extranjera u otro formato</em>.</li>
            <li>Un mismo vehículo no puede estar dos veces adentro.</li>
            <li>Si tildás <em>Imprimir ticket al registrar</em>, el comprobante de ingreso se imprime solo. El sistema se acuerda de tu elección.</li>
          </ul>
        </section>

        <section>
          <h3>Cobrar una salida</h3>
          <ul>
            <li>En la lista de vehículos adentro, tocá <em>Cobrar</em> y confirmá. Se calcula el importe final en ese momento.</li>
            <li>Si el vehículo estuvo menos que la tolerancia, aparece <em>Sin cargo</em>.</li>
            <li>Al terminar podés imprimir el comprobante de pago, que lleva el mismo número que el ticket de ingreso.</li>
            <li>Si cargaste un ingreso por error, usá <em>Anular</em>: no genera cobro ni comprobante y libera la patente.</li>
          </ul>
        </section>

        <section>
          <h3>Tarifas</h3>
          <ul>
            <li><strong>Tolerancia:</strong> hasta ese tiempo no se cobra. Si se pasa, se cobra desde el minuto cero.</li>
            <li><strong>Fracción:</strong> se cobra por tramos (por ejemplo, de 30 minutos). Cada tramo empezado se cobra completo.</li>
            <li><strong>Tope diario:</strong> lo máximo que puede costar un bloque de 24 horas. Podés dejarlo sin tope.</li>
            <li>Los cambios valen para los cobros nuevos. Lo que ya se cobró no se modifica.</li>
          </ul>
        </section>

        <section>
          <h3>Reportes y panel</h3>
          <ul>
            <li><strong>Panel:</strong> ocupación, ingresos y ganancia de hoy, y los gráficos de los últimos 7, 14 o 30 días. Se actualiza solo cada minuto.</li>
            <li><strong>Reportes:</strong> filtrá por fechas, tipo de vehículo o patente. Desde cada fila podés reimprimir el comprobante de pago.</li>
            <li>La ganancia de un día cuenta las salidas de ese día.</li>
          </ul>
        </section>

        <section>
          <h3>Tickets e impresión</h3>
          <ul>
            <li>Los datos que salen en el ticket (nombre, dirección, CUIT, teléfono y leyenda) se cargan en <strong>Mi local</strong>.</li>
            <li>El ticket sale en formato angosto y en blanco y negro, aunque uses el tema oscuro. Desde el diálogo de impresión también podés <em>Guardar como PDF</em>.</li>
            <li>No es una factura: el ticket lo aclara al pie.</li>
          </ul>
        </section>

        <section>
          <h3>Tu cuenta</h3>
          <ul>
            <li>En <strong>Perfil</strong> podés cambiar el usuario, la contraseña y la foto (PNG, JPEG o WebP, hasta 512 KB).</li>
            <li>Si te equivocás cinco veces seguidas con la contraseña, la cuenta se bloquea 15 minutos por seguridad.</li>
            <li>El botón del sol y la luna cambia entre tema claro y oscuro.</li>
          </ul>
        </section>
      </div>

      <div class="modal-actions">
        <button type="button" class="btn btn-primary" (click)="closed.emit()">Entendido</button>
      </div>
    </app-modal>
  `,
})
export class HelpDialog {
  readonly closed = output<void>();
}
