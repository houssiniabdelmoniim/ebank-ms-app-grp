import { Component, input } from '@angular/core';
import { RollingAmount } from '../../design/rolling-amount';

@Component({
  imports: [RollingAmount],
  selector: 'app-credit-card',
  styleUrl: './credit-card.css',
  templateUrl: './credit-card.html',
})
export class CreditCard {
  readonly name = input.required<string>();
  readonly amount = input.required<number>();
  readonly months = input.required<number>();
}
