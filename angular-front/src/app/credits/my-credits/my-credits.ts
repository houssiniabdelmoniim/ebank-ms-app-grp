import { Component, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { httpResource } from '@angular/common/http';
import { RouterLink } from '@angular/router';
import { environment } from '../../../environments/environment';
import { formatAmount } from '../../model/account.model';
import { CreditRequest, CreditStatus } from '../../model/credit.model';
import { RibbonScene } from '../../services/ribbon-scene';

const FILTERS: { label: string; status?: CreditStatus }[] = [
  { label: 'Toutes' },
  { label: 'En attente', status: 'PENDING' },
  { label: 'Acceptées', status: 'ACCEPTED' },
  { label: 'Refusées', status: 'REFUSED' },
];

const STATUS = {
  PENDING: { label: 'en attente', icon: 'bi-hourglass-split', palette: 'current' },
  ACCEPTED: { label: 'acceptée', icon: 'bi-check-lg', palette: 'accepted' },
  REFUSED: { label: 'refusée', icon: 'bi-x-lg', palette: 'refused' },
} as const;

@Component({
  imports: [DatePipe, RouterLink],
  selector: 'app-my-credits',
  styleUrl: './my-credits.css',
  templateUrl: './my-credits.html',
})
export class MyCredits {
  protected readonly filters = FILTERS;
  protected readonly status = STATUS;
  protected readonly formatAmount = formatAmount;

  protected credits = httpResource<CreditRequest[]>(() => `${environment.gatewayUrl}/CREDIT-SERVICE/credits/me`);
  protected filter = signal(0);
  private selectedReference = signal('');

  protected all = computed(() => (this.credits.hasValue() ? this.credits.value() : []));
  protected shown = computed(() => {
    const { status } = FILTERS[this.filter()];
    return this.all().filter((credit) => !status || credit.status === status);
  });
  protected selected = computed(
    () => this.shown().find((credit) => credit.reference === this.selectedReference()) ?? this.shown().at(0),
  );
  protected activeRow = computed(() => this.shown().findIndex((credit) => credit === this.selected()));

  constructor() {
    inject(RibbonScene).use(() => ({
      page: 'notifications',
      palette: STATUS[this.selected()?.status ?? 'PENDING'].palette,
    }));
  }

  protected select(reference: string) {
    this.selectedReference.set(reference);
  }
}
