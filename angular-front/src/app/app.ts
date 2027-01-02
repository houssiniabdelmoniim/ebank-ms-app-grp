import { Component, computed, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService, Role } from './services/auth';
import { Logo } from './design/logo';
import { Ribbon } from './design/ribbon';
import { SplashScreen } from './services/splash-screen';

interface NavLink {
  path: string;
  label: string;
  role?: Role;
}

const LINKS: NavLink[] = [
  { path: '/accounts', label: 'Comptes' },
  { path: '/ebank-bot', label: 'Assistant' },
  { path: '/credits', label: 'Crédits', role: 'CLIENT' },
  { path: '/notifications', label: 'Notifications', role: 'CLIENT' },
  { path: '/releves', label: 'Relevés', role: 'CLIENT' },
  { path: '/lier-telegram', label: 'Telegram', role: 'CLIENT' },
  { path: '/conseiller/demandes', label: 'Demandes', role: 'CONSEILLER' },
  { path: '/conseiller/tableau-de-bord', label: 'Tableau de bord', role: 'CONSEILLER' },
];

@Component({
  imports: [RouterOutlet, RouterLink, RouterLinkActive, Logo, Ribbon],
  selector: 'app-root',
  styleUrl: './app.css',
  templateUrl: './app.html',
})
export class App {
  protected authService = inject(AuthService);

  protected links = computed(() =>
    LINKS.filter((link) => !link.role || (this.authService.isAuthenticated() && this.authService.hasRole(link.role))),
  );

  constructor() {
    inject(SplashScreen).leaveWhenReady();
  }
}
