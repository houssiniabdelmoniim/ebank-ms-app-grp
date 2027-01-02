import { Component, computed, input, model } from '@angular/core';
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
  // Valeurs où le curseur s'arrête, de la plus petite à la plus grande
  readonly stops = input.required<number[]>();
  readonly value = model<number | null>(null);

  // Le champ accepte toutes les valeurs : le curseur se place sur l'arrêt juste avant
  protected position = computed(() => Math.max(0, this.stops().filter((stop) => stop <= (this.value() ?? 0)).length - 1));
  protected filled = computed(() => `${(this.position() / (this.stops().length - 1)) * 100}%`);

  protected slide(position: string) {
    this.value.set(this.stops()[Number(position)]);
  }
}
