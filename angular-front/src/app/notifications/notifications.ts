import {Component} from '@angular/core';
import {DatePipe} from '@angular/common';
import {httpResource} from '@angular/common/http';
import {environment} from '../../environments/environment';
import {CreditNotification} from '../model/notification.model';

@Component({
  imports: [
    DatePipe
  ],
  selector: 'app-notifications',
  templateUrl: './notifications.html',
})
export class Notifications {
  protected notifications = httpResource<CreditNotification[]>(
    () => `${environment.gatewayUrl}/NOTIFICATION-SERVICE/notifications/me`
  );
}
