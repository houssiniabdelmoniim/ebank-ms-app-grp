import { Routes } from '@angular/router';
import {Accounts} from './accounts/accounts';
import {BotUi} from './bot-ui/bot-ui';
import {Notifications} from './notifications/notifications';
import {NewCredit} from './credits/new-credit/new-credit';
import {MyCredits} from './credits/my-credits/my-credits';
import {Releves} from './releves/releves';
import {TelegramLink} from './telegram-link/telegram-link';
import {CreditList} from './conseiller/client-list/client-list';
import {Dashboard} from './conseiller/dashboard/dashboard';
import {Forbidden} from './forbidden/forbidden';
import {NotFound} from './not-found/not-found';
import {authGuard} from './guards/auth-guard';

export const routes: Routes = [
  {path: '', pathMatch: 'full', redirectTo: 'accounts'},
  {path: 'accounts', component: Accounts, canActivate: [authGuard()]},
  {path: 'ebank-bot', component: BotUi, canActivate: [authGuard()]},
  {path: 'credits/nouvelle-demande', component: NewCredit, canActivate: [authGuard('CLIENT')]},
  {path: 'credits', component: MyCredits, canActivate: [authGuard('CLIENT')]},
  {path: 'notifications', component: Notifications, canActivate: [authGuard('CLIENT')]},
  {path: 'releves', component: Releves, canActivate: [authGuard('CLIENT')]},
  {path: 'lier-telegram', component: TelegramLink, canActivate: [authGuard('CLIENT')]},
  {path: 'conseiller/demandes', component: CreditList, canActivate: [authGuard('CONSEILLER')]},
  {path: 'conseiller/tableau-de-bord', component: Dashboard, canActivate: [authGuard('CONSEILLER')]},
  {path: 'acces-refuse', component: Forbidden},
  // Toujours en dernier : cette route accepte toutes les adresses
  {path: '**', component: NotFound}
];
