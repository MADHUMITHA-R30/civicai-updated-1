import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from './auth.service';

export const authGuard: CanActivateFn = (route) => {
  const auth = inject(AuthService);
  const router = inject(Router);
  if (!auth.isLoggedIn()) return router.createUrlTree(['/login']);
  const allowedRoles = route.data['roles'] as string[] | undefined;
  if (allowedRoles && !allowedRoles.includes(auth.getRole() || '')) {
    const role = auth.getRole();
    if (role === 'ROLE_CITIZEN') return router.createUrlTree(['/citizen-home']);
    if (role === 'ROLE_SUPER_ADMIN') return router.createUrlTree(['/super-admin']);
    return router.createUrlTree(['/admin/dashboard']);
  }
  return true;
};
