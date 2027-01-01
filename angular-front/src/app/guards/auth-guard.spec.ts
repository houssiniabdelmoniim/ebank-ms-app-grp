import { TestBed } from '@angular/core/testing';
import { ActivatedRouteSnapshot, provideRouter, RouterStateSnapshot } from '@angular/router';
import { vi } from 'vitest';
import { AuthService, Role } from '../services/auth';
import { authGuard } from './auth-guard';

describe('authGuard', () => {
  const login = vi.fn(async () => undefined);

  function runGuard(connected: boolean, userRole: Role, requiredRole?: Role) {
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        {
          provide: AuthService,
          useValue: { isAuthenticated: () => connected, hasRole: (role: Role) => role === userRole, login },
        },
      ],
    });
    const state = { url: '/notifications' } as RouterStateSnapshot;
    return TestBed.runInInjectionContext(() => authGuard(requiredRole)({} as ActivatedRouteSnapshot, state));
  }

  beforeEach(() => login.mockClear());

  it('envoie vers Keycloak un utilisateur non connecté', async () => {
    expect(await runGuard(false, 'CLIENT')).toBe(false);
    expect(login).toHaveBeenCalledWith('/notifications');
  });

  it('laisse passer le bon rôle', async () => {
    expect(await runGuard(true, 'CLIENT', 'CLIENT')).toBe(true);
  });

  it('redirige un mauvais rôle vers la page de refus', async () => {
    expect(String(await runGuard(true, 'CONSEILLER', 'CLIENT'))).toBe('/acces-refuse');
  });
});
