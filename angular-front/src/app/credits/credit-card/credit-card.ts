import { Component, input } from '@angular/core';
import { RollingAmount } from '../../design/rolling-amount';
import { Silk } from '../../design/silk';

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

  protected readonly silkShape = [0.7, 0.5, 0.5, 0.24];
}
