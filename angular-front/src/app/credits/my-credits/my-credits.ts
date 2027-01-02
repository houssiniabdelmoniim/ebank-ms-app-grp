import { Component, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { httpResource } from '@angular/common/http';
import { RouterLink } from '@angular/router';
import { environment } from '../../../environments/environment';
import { formatAmount } from '../../model/account.model';
import { CreditRequest, CreditStatus } from '../../model/credit.model';
import { RibbonScene } from '../../services/ribbon-scene';
import { CreditCard } from '../credit-card/credit-card';
import { CreditProgress } from '../credit-progress/credit-progress';
import { CREDIT_STATUS } from '../credit-status';

const FILTERS: { label: string; status?: CreditStatus }[] = [
  { label: 'Toutes' },
  { label: 'En attente', status: 'PENDING' },
  { label: 'Acceptées', status: 'ACCEPTED' },
  { label: 'Refusées', status: 'REFUSED' },
];

@Component({
  imports: [CreditCard, CreditProgress, DatePipe, RouterLink],
  selector: 'app-my-credits',
  styleUrl: './my-credits.css',
  templateUrl: './my-credits.html',
})
export class MyCredits {
  protected readonly filters = FILTERS;
  protected readonly status = CREDIT_STATUS;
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
      palette: CREDIT_STATUS[this.selected()?.status ?? 'PENDING'].palette,
    }));
  }

  protected select(reference: string) {
    this.selectedReference.set(reference);
  }

  protected move(step: number) {
    const shown = this.shown();
    this.select(shown[(this.activeRow() + step + shown.length) % shown.length].reference);
  }
}
