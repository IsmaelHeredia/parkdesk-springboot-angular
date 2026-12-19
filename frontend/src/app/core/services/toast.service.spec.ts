import { TestBed } from '@angular/core/testing';
import { ToastService } from './toast.service';

describe('ToastService', () => {
  let service: ToastService;

  beforeEach(() => {
    jest.useFakeTimers();
    service = TestBed.inject(ToastService);
  });

  afterEach(() => jest.useRealTimers());

  it('agrega un aviso de éxito y lo quita solo a los 4 segundos', () => {
    service.success('Guardado');
    expect(service.toasts()).toEqual([expect.objectContaining({ kind: 'success', message: 'Guardado' })]);

    jest.advanceTimersByTime(3999);
    expect(service.toasts()).toHaveLength(1);
    jest.advanceTimersByTime(1);
    expect(service.toasts()).toHaveLength(0);
  });

  it('los errores duran más (7 segundos)', () => {
    service.error('Falló');
    jest.advanceTimersByTime(6999);
    expect(service.toasts()).toHaveLength(1);
    jest.advanceTimersByTime(1);
    expect(service.toasts()).toHaveLength(0);
  });

  it('se puede cerrar a mano y los ids no se repiten', () => {
    service.success('uno');
    service.success('dos');
    const [first, second] = service.toasts();
    expect(first.id).not.toBe(second.id);

    service.dismiss(first.id);
    expect(service.toasts().map((t) => t.message)).toEqual(['dos']);
  });
});
