import { FormControl, FormGroup } from '@angular/forms';
import { fieldsMatch, passwordRules } from './validators';

describe('passwordRules', () => {
  const check = (value: string) => passwordRules(new FormControl(value));

  it('acepta una contraseña razonable y deja pasar el vacío (lo cubre required)', () => {
    expect(check('Clave-segura-9')).toBeNull();
    expect(check('')).toBeNull();
  });

  it('rechaza cortas, sin letra o sin número', () => {
    expect(check('corta1')).toEqual({ weak: true });
    expect(check('sinnumeros')).toEqual({ weak: true });
    expect(check('12345678')).toEqual({ weak: true });
  });

  it('rechaza más de 72 bytes (límite de BCrypt)', () => {
    expect(check('a1' + 'x'.repeat(71))).toEqual({ tooLong: true });
  });

  it('cuenta bytes y no caracteres', () => {
    expect(check('a1' + 'ñ'.repeat(36))).toEqual({ tooLong: true });
  });
});

describe('fieldsMatch', () => {
  const group = (a: string, b: string) =>
    new FormGroup({ pass: new FormControl(a), confirm: new FormControl(b) });

  it('es válido si coinciden y marca "mismatch" si no', () => {
    const validator = fieldsMatch('pass', 'confirm');
    expect(validator(group('abc', 'abc'))).toBeNull();
    expect(validator(group('abc', 'abd'))).toEqual({ mismatch: true });
  });
});
