import { Component, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { httpResource } from '@angular/common/http';
import { environment } from '../../environments/environment';
import { CreditNotification } from '../model/notification.model';
import { RibbonScene } from '../services/ribbon-scene';
import { DecisionDeck } from './decision-deck/decision-deck';

type Status = CreditNotification['status'];

const FILTERS: { label: string; status?: Status }[] = [
  { label: 'Toutes' },
  { label: 'Acceptées', status: 'ACCEPTED' },
  { label: 'Refusées', status: 'REFUSED' },
];

@Component({
  imports: [DatePipe, DecisionDeck],
  selector: 'app-notifications',
  styleUrl: './notifications.css',
  templateUrl: './notifications.html',
})
export class Notifications {
  protected readonly filters = FILTERS;
  protected notifications = httpResource<CreditNotification[]>(
    () => `${environment.gatewayUrl}/NOTIFICATION-SERVICE/notifications/me`
  );

  protected filter = signal(0);
  private selectedId = signal<number | undefined>(undefined);

  protected all = computed(() => (this.notifications.hasValue() ? this.notifications.value() : []));
  protected shown = computed(() => {
    const { status } = FILTERS[this.filter()];
    return this.all().filter((notification) => !status || notification.status === status);
  });
  protected selected = computed(
    () => this.shown().find((notification) => notification.id === this.selectedId()) ?? this.shown().at(0),
  );
  protected activeRow = computed(() => this.shown().findIndex((notification) => notification === this.selected()));
  protected acceptedCount = computed(() => this.all().filter(({ status }) => status === 'ACCEPTED').length);

  constructor() {
    inject(RibbonScene).use(() => ({
      page: 'notifications',
      palette: this.selected()?.status === 'REFUSED' ? 'refused' : 'accepted',
    }));
  }

  protected select(id: number) {
    this.selectedId.set(id);
  }

  protected move(step: number) {
    const shown = this.shown();
    this.select(shown[(this.activeRow() + step + shown.length) % shown.length].id);
  }
}
