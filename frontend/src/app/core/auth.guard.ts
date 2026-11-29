import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from './auth.service';
import { Role } from './models';

/** Route is only for logged-in users. */
export const authGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  return auth.isLoggedIn() ? true : inject(Router).createUrlTree(['/login']);
};

/**
 * Route is only for some roles: put them in the route's data, e.g. data: { roles: ['SUPERVISOR'] }.
 * This only hides screens. The real protection is the backend's role check on each endpoint.
 */
export const roleGuard: CanActivateFn = (route) => {
  const auth = inject(AuthService);
  const roles = route.data['roles'] as Role[] | undefined;
  if (!roles || auth.hasAnyRole(roles)) return true;
  return inject(Router).createUrlTree(['/forbidden']);
};
