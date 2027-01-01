import { Component, computed, input, output } from '@angular/core';
import { DatePipe } from '@angular/common';
import { Silk } from '../../design/silk';
import { Tilt } from '../../design/tilt';
import { CreditNotification } from '../../model/notification.model';

const MAX_CARDS = 5;

@Component({
  imports: [DatePipe, Silk, Tilt],
  selector: 'app-decision-deck',
  styleUrl: './decision-deck.css',
  templateUrl: './decision-deck.html',
})
export class DecisionDeck {
  readonly decisions = input.required<CreditNotification[]>();
  readonly active = input.required<number>();
  readonly chosen = output<number>();

  protected readonly restAngles = [10, -20, 4];
  protected readonly silkShape = [0.7, 0.56, 0.5, 0.2];
  // La décision choisie passe devant, les suivantes se rangent derrière elle
  protected cards = computed(() => {
    const decisions = this.decisions();
    return decisions
      .map((decision, index) => ({
        decision,
        depth: (index - this.active() + decisions.length) % decisions.length,
      }))
      .filter((card) => card.depth < MAX_CARDS);
  });
}
