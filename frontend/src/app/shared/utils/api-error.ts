import { HttpErrorResponse } from '@angular/common/http';

interface ProblemBody {
  detail?: string;
  title?: string;
  errors?: Record<string, string>;
}

export function apiErrorMessage(
  error: unknown,
  fallback = 'Ocurrió un error inesperado. Intentá de nuevo.',
): string {
  if (!(error instanceof HttpErrorResponse)) {
    return fallback;
  }
  if (error.status === 0) {
    return 'No se pudo conectar con el servidor. Verificá que el sistema esté en marcha.';
  }
  const body = error.error as ProblemBody | null;
  if (body && typeof body === 'object') {
    const fieldErrors = body.errors ? Object.values(body.errors) : [];
    if (fieldErrors.length > 0) {
      return fieldErrors.join(' ');
    }
    if (body.detail) {
      return body.detail;
    }
  }
  if (error.status === 413) {
    return 'El archivo es demasiado grande.';
  }
  if (error.status >= 500) {
    return 'El servidor tuvo un problema. Intentá de nuevo en unos minutos.';
  }
  return fallback;
}
