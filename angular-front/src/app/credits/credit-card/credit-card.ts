import { Component, input } from '@angular/core';
import { RollingAmount } from '../../design/rolling-amount';
import { Silk } from '../../design/silk';
import { Tilt } from '../../design/tilt';
import { CreditStatus } from '../../model/credit.model';
import { CREDIT_STATUS } from '../credit-status';

@Component({
  imports: [RollingAmount, Silk, Tilt],
  selector: 'app-credit-card',
  styleUrl: './credit-card.css',
  templateUrl: './credit-card.html',
})
export class CreditCard {
  readonly name = input.required<string>();
  readonly amount = input.required<number>();
  readonly months = input.required<number>();
  // Sans statut, la carte montre un projet pas encore envoyé
  readonly status = input<CreditStatus>();

  protected readonly look = CREDIT_STATUS;
  protected readonly restAngles = [10, -18, 4];
  protected readonly silkShape = [0.7, 0.5, 0.5, 0.24];
}
