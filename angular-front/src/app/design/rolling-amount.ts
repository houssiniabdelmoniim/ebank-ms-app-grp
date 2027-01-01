import { Component, computed, input } from '@angular/core';
import { formatAmount } from '../model/account.model';

@Component({
  selector: 'app-rolling-amount',
  template: `
    @for (sign of signs(); track $index) {
      @if (sign.digit) {
        <span class="cell" aria-hidden="true">
          <span class="reel" [style.transform]="sign.move">
            @for (digit of digits; track digit) {
              <span>{{ digit }}</span>
            }
          </span>
        </span>
      } @else {
        <span aria-hidden="true" [class.space]="sign.text !== ','">{{ sign.text }}</span>
      }
    }
  `,
  styles: `
    :host {
      display: flex;
      line-height: 1.12;
      font-variant-numeric: tabular-nums;
      white-space: nowrap;
    }

    .cell {
      height: 1.12em;
      margin-inline: -0.07em;
      padding-inline: 0.07em;
      overflow: hidden;
    }

    .reel {
      display: block;
      transition: transform 0.95s var(--eb-out);
    }

    .reel span {
      display: block;
      height: 1.12em;
    }

    .space {
      width: 0.2em;
    }
  `,
  host: { role: 'img', '[attr.aria-label]': 'text()' },
})
export class RollingAmount {
  readonly amount = input.required<number>();

  protected readonly digits = [0, 1, 2, 3, 4, 5, 6, 7, 8, 9];
  protected text = computed(() => formatAmount(this.amount()));
  protected signs = computed(() =>
    [...this.text()].map((text) => ({
      text,
      digit: /\d/.test(text),
      move: `translateY(${Number(text) * -10}%)`,
    })),
  );
}
