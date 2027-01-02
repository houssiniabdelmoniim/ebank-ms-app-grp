import { Component, input } from '@angular/core';
import { DatePipe } from '@angular/common';
import { CreditRequest } from '../../model/credit.model';
import { CREDIT_STATUS } from '../credit-status';

@Component({
  imports: [DatePipe],
  selector: 'app-credit-progress',
  styleUrl: './credit-progress.css',
  templateUrl: './credit-progress.html',
})
export class CreditProgress {
  readonly credit = input.required<CreditRequest>();

  protected readonly look = CREDIT_STATUS;
}
