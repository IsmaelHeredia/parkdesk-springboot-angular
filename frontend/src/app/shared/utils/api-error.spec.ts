import { HttpErrorResponse } from '@angular/common/http';
import { apiErrorMessage } from './api-error';

const http = (status: number, error: unknown = null) => new HttpErrorResponse({ status, error });

describe('apiErrorMessage', () => {
  it('usa el mensaje de respaldo si no es un error HTTP', () => {
    expect(apiErrorMessage(new Error('x'))).toContain('error inesperado');
    expect(apiErrorMessage('x', 'Mi respaldo')).toBe('Mi respaldo');
  });

  it('avisa cuando no hay conexión con el servidor', () => {
    expect(apiErrorMessage(http(0))).toContain('No se pudo conectar');
  });

  it('muestra el detalle que manda el backend', () => {
    expect(apiErrorMessage(http(422, { detail: 'La patente es inválida' }))).toBe('La patente es inválida');
  });

  it('une los errores de campos si los hay', () => {
    const error = http(400, { detail: 'Revisá los campos', errors: { a: 'Falta A.', b: 'Falta B.' } });
    expect(apiErrorMessage(error)).toBe('Falta A. Falta B.');
  });

  it('traduce 413 y los errores 5xx sin detalle', () => {
    expect(apiErrorMessage(http(413))).toContain('demasiado grande');
    expect(apiErrorMessage(http(503))).toContain('servidor');
  });

  it('usa el respaldo en otros casos', () => {
    expect(apiErrorMessage(http(404), 'No existe')).toBe('No existe');
  });
});
