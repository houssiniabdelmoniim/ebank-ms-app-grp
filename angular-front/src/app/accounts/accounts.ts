import { Component, computed, DestroyRef, inject, linkedSignal, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { Router } from '@angular/router';
import { QuestionForm } from '../bot-ui/question-form/question-form';
import { RollingAmount } from '../design/rolling-amount';
import { Silk } from '../design/silk';
import { accountLabel, formatAmount, isSaving, shortId, totalBalance } from '../model/account.model';
import { AccountStore } from '../services/account-store';
import { RibbonScene } from '../services/ribbon-scene';
import { AccountCard } from './account-card/account-card';

const COPIED_DELAY = 1800;
const ALL_CUSTOMERS = null;

@Component({
  imports: [AccountCard, DatePipe, DecimalPipe, QuestionForm, RollingAmount, Silk],
  selector: 'app-accounts',
  styleUrl: './accounts.css',
  templateUrl: './accounts.html',
})
export class Accounts {
  protected store = inject(AccountStore);
  private router = inject(Router);

  protected readonly accountLabel = accountLabel;
  protected readonly formatAmount = formatAmount;
  protected readonly isSaving = isSaving;
  protected readonly shortId = shortId;
  protected readonly silkShape = [0.62, 0.3, 0.8, 0.18];

  protected selected = this.store.selected;
  protected copied = signal(false);
  private copyTimer?: ReturnType<typeof setTimeout>;

  // Le filtre suit le client du compte choisi, sauf quand on affiche tous les clients
  protected customer = linkedSignal<number | undefined, number | null | undefined>({
    source: () => this.selected()?.customerId,
    computation: (customerId, previous) => (previous?.value === ALL_CUSTOMERS ? ALL_CUSTOMERS : customerId),
  });
  protected tabs = computed(() => {
    const ids = [...new Set(this.store.accounts().map((account) => account.customerId))];
    return [{ id: ALL_CUSTOMERS, label: 'Tous' }, ...ids.map((id) => ({ id, label: `Client ${id}` }))];
  });
  protected activeTab = computed(() => this.tabs().findIndex((tab) => tab.id === this.customer()));
  protected accounts = computed(() =>
    this.store.accounts().filter((account) => this.customer() === ALL_CUSTOMERS || account.customerId === this.customer()),
  );
  protected activeRow = computed(() => this.accounts().findIndex((account) => account.id === this.selected()?.id));
  protected total = computed(() => totalBalance(this.accounts()));
  protected share = computed(() => ((this.selected()?.balance ?? 0) / (this.total() || 1)) * 100);
  protected highest = computed(() => Math.max(1, ...this.accounts().map((account) => account.balance)));
  protected examples = computed(() => {
    const account = this.selected();
    return account
      ? [`Quel est le solde du compte ${account.id} ?`, `Quels sont les comptes du client ${account.customerId} ?`]
      : [];
  });

  constructor() {
    inject(RibbonScene).use(() => {
      const account = this.selected();
      return { page: 'accounts', palette: account && isSaving(account) ? 'saving' : 'current' };
    });
    inject(DestroyRef).onDestroy(() => clearTimeout(this.copyTimer));
    if (this.store.resource.hasValue()) this.store.resource.reload();
  }

  protected showCustomer(id: number | null | undefined) {
    this.customer.set(id);
    if (this.activeRow() < 0) this.store.select(this.accounts()[0].id);
  }

  protected move(step: number) {
    const accounts = this.accounts();
    this.store.select(accounts[(this.activeRow() + step + accounts.length) % accounts.length].id);
  }

  protected ask(question: string) {
    this.router.navigate(['/ebank-bot'], { queryParams: { question } });
  }

  protected async copyId(id: string) {
    await navigator.clipboard.writeText(id);
    this.copied.set(true);
    clearTimeout(this.copyTimer);
    this.copyTimer = setTimeout(() => this.copied.set(false), COPIED_DELAY);
  }
}
