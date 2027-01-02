import { Component, computed, input } from '@angular/core';
import { formatAmount } from '../../model/account.model';
import { monthlyPayment } from '../../model/credit.model';

@Component({
  selector: 'app-credit-cost',
  styleUrl: './credit-cost.css',
  templateUrl: './credit-cost.html',
})
export class CreditCost {
  readonly amount = input.required<number>();
  readonly months = input.required<number>();

  protected readonly formatAmount = formatAmount;
  protected total = computed(() => monthlyPayment(this.amount(), this.months()) * this.months());
  protected share = computed(() => (this.amount() / this.total()) * 100);
}
