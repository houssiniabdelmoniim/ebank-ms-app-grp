import { Routes } from '@angular/router';
import {Accounts} from './accounts/accounts';
import {BotUi} from './bot-ui/bot-ui';
import {Notifications} from './notifications/notifications';
import {Releves} from './releves/releves';
import {TelegramLink} from './telegram-link/telegram-link';
import {Forbidden} from './forbidden/forbidden';
import {authGuard} from './guards/auth-guard';

export const routes: Routes = [
  {path: '', pathMatch: 'full', redirectTo: 'accounts'},
  {path: 'accounts', component: Accounts, canActivate: [authGuard()]},
  {path: 'ebank-bot', component: BotUi, canActivate: [authGuard()]},
  {path: 'notifications', component: Notifications, canActivate: [authGuard('CLIENT')]},
  {path: 'releves', component: Releves, canActivate: [authGuard('CLIENT')]},
  {path: 'lier-telegram', component: TelegramLink, canActivate: [authGuard('CLIENT')]},
  {path: 'acces-refuse', component: Forbidden}
];
