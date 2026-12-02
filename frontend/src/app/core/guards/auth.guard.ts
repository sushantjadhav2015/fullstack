import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { Role } from '../models/role.model';
import { AuthService } from '../services/auth.service';

export const authGuard: CanActivateFn = (route, state) => {
  const auth = inject(AuthService);
  const router = inject(Router);

  if (!auth.isLoggedIn()) {
    return router.createUrlTree(['/login'], { queryParams: { returnUrl: state.url } });
  }

  const allowedRoles = route.data['roles'] as Role[] | undefined;

  // No roles on the route means any logged-in user may open it.
  if (!allowedRoles?.length || auth.hasAnyRole(allowedRoles)) {
    return true;
  }

  return router.createUrlTree(['/unauthorized']);
};
