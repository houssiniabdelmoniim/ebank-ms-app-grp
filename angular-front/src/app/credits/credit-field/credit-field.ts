import { Component, input, model } from '@angular/core';
import { FormsModule } from '@angular/forms';

@Component({
  imports: [FormsModule],
  selector: 'app-credit-field',
  styleUrl: './credit-field.css',
  templateUrl: './credit-field.html',
})
export class CreditField {
  readonly name = input.required<string>();
  readonly label = input.required<string>();
  readonly help = input.required<string>();
  readonly error = input('');
  readonly value = model<number | null>(null);
}
