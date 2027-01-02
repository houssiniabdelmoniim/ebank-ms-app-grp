import { Component, computed, inject, signal } from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { environment } from '../../../environments/environment';
import { RollingAmount } from '../../design/rolling-amount';
import { formatAmount } from '../../model/account.model';
import {
  AMOUNT_STOPS,
  CREDIT_LIMITS,
  CreditRequest,
  EXAMPLE_YEARLY_RATE,
  MONTH_STOPS,
  monthlyPayment,
} from '../../model/credit.model';
import { RibbonScene } from '../../services/ribbon-scene';
import { CreditCard } from '../credit-card/credit-card';
import { CreditCost } from '../credit-cost/credit-cost';
import { CreditField } from '../credit-field/credit-field';
import { CreditProgress } from '../credit-progress/credit-progress';
import { CreditSchedule } from '../credit-schedule/credit-schedule';

const { minAmount, maxAmount, minMonths, maxMonths } = CREDIT_LIMITS;

// Proposition de départ, que le client change librement
const START = { amount: 50000, months: 24 };

@Component({
  imports: [
    CreditCard,
    CreditCost,
    CreditField,
    CreditProgress,
    CreditSchedule,
    DecimalPipe,
    FormsModule,
    RollingAmount,
    RouterLink,
  ],
  selector: 'app-new-credit',
  styleUrl: './new-credit.css',
  templateUrl: './new-credit.html',
})
export class NewCredit {
  private http = inject(HttpClient);

  protected readonly limits = CREDIT_LIMITS;
  protected readonly amountStops = AMOUNT_STOPS;
  protected readonly monthStops = MONTH_STOPS;
  protected readonly formatAmount = formatAmount;
  protected readonly ratePercent = EXAMPLE_YEARLY_RATE * 100;

  protected step = signal<'form' | 'review' | 'done'>('form');
  protected amount = signal<number | null>(START.amount);
  protected months = signal<number | null>(START.months);
  // Les erreurs s'affichent seulement après un premier essai
  protected checked = signal(false);
  protected sending = signal(false);
  protected error = signal('');
  protected sent = signal<CreditRequest | null>(null);

  protected amountError = computed(() => {
    const amount = this.amount();
    if (amount === null || amount < minAmount || amount > maxAmount) {
      return `Entrez un montant entre ${minAmount} et ${maxAmount}.`;
    }
    return Number(amount.toFixed(2)) === amount ? '' : 'Entrez deux décimales au maximum.';
  });
  protected monthsError = computed(() => {
    const months = this.months();
    const valid = months !== null && Number.isInteger(months) && months >= minMonths && months <= maxMonths;
    return valid ? '' : `Entrez une durée entre ${minMonths} et ${maxMonths} mois.`;
  });

  // Vide tant que le montant et la durée ne sont pas valides
  protected payment = computed(() =>
    this.amountError() || this.monthsError() ? null : monthlyPayment(this.amount()!, this.months()!),
  );

  constructor() {
    inject(RibbonScene).use(() => ({
      page: 'accounts',
      palette: this.step() === 'done' ? 'accepted' : 'current',
    }));
  }

  protected review() {
    this.checked.set(true);
    if (this.amountError() || this.monthsError()) return;
    this.error.set('');
    this.step.set('review');
  }

  protected send() {
    if (this.sending()) return;
    this.sending.set(true);
    this.error.set('');
    this.http
      .post<CreditRequest>(`${environment.gatewayUrl}/CREDIT-SERVICE/credits`, {
        amount: this.amount(),
        durationMonths: this.months(),
      })
      .subscribe({
        next: (credit) => {
          this.sent.set(credit);
          this.sending.set(false);
          this.step.set('done');
        },
        error: (response: HttpErrorResponse) => {
          // Sans réponse claire du service, la demande a pu être enregistrée quand même
          this.error.set(
            (response.status === 400 && response.error?.detail) ||
              'Nous ne savons pas si votre demande est bien partie. Vérifiez dans « Mes demandes » avant de recommencer.',
          );
          this.sending.set(false);
        },
      });
  }

  protected restart() {
    this.amount.set(START.amount);
    this.months.set(START.months);
    this.sent.set(null);
    this.checked.set(false);
    this.step.set('form');
  }
}
