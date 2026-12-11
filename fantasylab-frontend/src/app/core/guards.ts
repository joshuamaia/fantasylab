import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from './auth.service';

/** Only authenticated users may enter the application shell. */
export const authGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  return auth.token() ? true : inject(Router).createUrlTree(['/login']);
};

/** Only administrators may open the administration area (the API enforces the same rule). */
export const adminGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  if (!auth.token()) {
    return inject(Router).createUrlTree(['/login']);
  }
  return auth.isAdmin() ? true : inject(Router).createUrlTree(['/dashboard']);
};

/** Signed-in users are sent away from the login page. */
export const guestGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  return auth.token() ? inject(Router).createUrlTree(['/dashboard']) : true;
};
