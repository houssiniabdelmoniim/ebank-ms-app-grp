import {inject} from '@angular/core';
import {CanActivateFn, Router} from '@angular/router';
import {AuthService, Role} from '../services/auth';
import {SplashScreen} from '../services/splash-screen';

export function authGuard(role?: Role): CanActivateFn {
  return async (route, state) => {
    const authService = inject(AuthService);
    const router = inject(Router);
    const splashScreen = inject(SplashScreen);

    if (!authService.isAuthenticated()) {
      await splashScreen.entrance();
      await authService.login(state.url);
      return false;
    }
    return !role || authService.hasRole(role) || router.parseUrl('/acces-refuse');
  };
}
