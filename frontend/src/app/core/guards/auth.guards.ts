import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from '../auth/auth.service';

const CHANGE_PASSWORD_URL = '/cambiar-clave';

export const authGuard: CanActivateFn = (_route, state) => {
  const auth = inject(AuthService);
  const router = inject(Router);

  if (!auth.isAuthenticated()) {
    const queryParams = state.url && state.url !== '/' ? { returnUrl: state.url } : {};
    return router.createUrlTree(['/login'], { queryParams });
  }
  if (auth.profile()?.mustChangePassword && !state.url.startsWith(CHANGE_PASSWORD_URL)) {
    return router.createUrlTree([CHANGE_PASSWORD_URL]);
  }
  return true;
};

export const guestGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  return auth.isAuthenticated() ? inject(Router).createUrlTree(['/']) : true;
};
