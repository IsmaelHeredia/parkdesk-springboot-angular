import { ValidationErrors, ValidatorFn } from '@angular/forms';

export const passwordRules: ValidatorFn = (control) => {
  const value = String(control.value ?? '');
  if (!value) {
    return null;
  }
  const errors: ValidationErrors = {};
  if (value.length < 8 || !/\p{L}/u.test(value) || !/\d/.test(value)) {
    errors['weak'] = true;
  }
  if (new TextEncoder().encode(value).length > 72) {
    errors['tooLong'] = true;
  }
  return Object.keys(errors).length > 0 ? errors : null;
};

export function fieldsMatch(first: string, second: string): ValidatorFn {
  return (group) => (group.get(first)?.value === group.get(second)?.value ? null : { mismatch: true });
}
