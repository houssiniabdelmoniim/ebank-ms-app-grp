import { Component, computed, input, linkedSignal } from '@angular/core';
import { formatAmount } from '../../model/account.model';
import { remainingByYear } from '../../model/credit.model';

@Component({
  selector: 'app-credit-schedule',
  styleUrl: './credit-schedule.css',
  templateUrl: './credit-schedule.html',
})
export class CreditSchedule {
  readonly amount = input.required<number>();
  readonly months = input.required<number>();

  protected readonly formatAmount = formatAmount;
  protected years = computed(() => remainingByYear(this.amount(), this.months()));
  // Garde l'année choisie tant que le crédit dure assez longtemps
  protected active = linkedSignal<number, number>({
    source: () => this.years().length,
    computation: (count, previous) => Math.min(previous?.value ?? 0, count - 1),
  });
}
