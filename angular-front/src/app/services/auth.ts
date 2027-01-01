import {Service, signal} from '@angular/core';
import Keycloak from 'keycloak-js';
import {environment} from '../../environments/environment';

export type Role = 'CLIENT' | 'CONSEILLER';

const MIN_TOKEN_VALIDITY_SECONDS = 30;

@Service()
export class AuthService {
  private keycloak = new Keycloak(environment.keycloak);
  private authenticated = signal(false);
  private name = signal('');

  public isAuthenticated = this.authenticated.asReadonly();
  public username = this.name.asReadonly();

  async init() {
    try {
      const authenticated = await this.keycloak.init({
        onLoad: 'check-sso',
        pkceMethod: 'S256',
        silentCheckSsoRedirectUri: `${window.location.origin}/silent-check-sso.html`,
        checkLoginIframe: false,
      });
      this.authenticated.set(authenticated);
      this.name.set(this.keycloak.tokenParsed?.['preferred_username'] ?? '');
    } catch (error) {
      console.error('Keycloak est injoignable', error);
    }
  }

  login(returnPath = '/') {
    return this.keycloak.login({redirectUri: window.location.origin + returnPath});
  }

  logout() {
    return this.keycloak.logout({redirectUri: window.location.origin});
  }

  hasRole(role: Role) {
    return this.keycloak.hasRealmRole(role);
  }

  async getToken() {
    if (!this.isAuthenticated()) return undefined;
    try {
      await this.keycloak.updateToken(MIN_TOKEN_VALIDITY_SECONDS);
    } catch {
      await this.login(window.location.pathname);
    }
    return this.keycloak.token;
  }
}
