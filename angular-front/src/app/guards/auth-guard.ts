import {inject} from '@angular/core';
import {CanActivateFn, Router} from '@angular/router';
import {AuthService, Role} from '../services/auth';

export function authGuard(role?: Role): CanActivateFn {
  return async (route, state) => {
    const authService = inject(AuthService);
    const router = inject(Router);

    if (!authService.isAuthenticated()) {
      await authService.login(state.url);
      return false;
    }
    return !role || authService.hasRole(role) || router.parseUrl('/acces-refuse');
  };
}
