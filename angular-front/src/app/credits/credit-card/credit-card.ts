import { Component, input } from '@angular/core';
import { RollingAmount } from '../../design/rolling-amount';
import { Silk } from '../../design/silk';
import { CreditStatus } from '../../model/credit.model';
import { CREDIT_STATUS } from '../credit-status';

@Component({
  imports: [RollingAmount, Silk],
  selector: 'app-credit-card',
  styleUrl: './credit-card.css',
  templateUrl: './credit-card.html',
})
export class CreditCard {
  readonly name = input.required<string>();
  readonly amount = input.required<number>();
  readonly months = input.required<number>();
  readonly status = input<CreditStatus>('PENDING');

  protected readonly look = CREDIT_STATUS;
  protected readonly silkShape = [0.7, 0.5, 0.5, 0.24];
}
