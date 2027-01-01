import { Component, effect, ElementRef, inject, input, signal, viewChild } from '@angular/core';
import { Logo } from '../../design/logo';
import { Silk } from '../../design/silk';
import { Tilt } from '../../design/tilt';
import { Account, accountLabel, formatAmount, isSaving, shortId } from '../../model/account.model';
import { RibbonScene } from '../../services/ribbon-scene';

const ARRIVAL: Keyframe[] = [
  { transform: 'translate3d(240px, -40px, -160px) rotateY(-70deg) rotateZ(14deg)', opacity: 0 },
  { transform: 'none', opacity: 1 },
];

@Component({
  imports: [Logo, Silk, Tilt],
  selector: 'app-account-card',
  styleUrl: './account-card.css',
  templateUrl: './account-card.html',
})
export class AccountCard {
  readonly account = input.required<Account>();

  protected flipped = signal(false);
  protected readonly restAngles = [6, -15, 5];
  protected readonly silkShape = [0.54, 0.44, 0.3, 0.3];
  protected readonly isSaving = isSaving;
  protected readonly accountLabel = accountLabel;
  protected readonly shortId = shortId;
  protected readonly formatAmount = formatAmount;

  private scene = inject(RibbonScene);
  private holder = viewChild.required<ElementRef<HTMLElement>>('holder');
  private shownId = '';

  constructor() {
    effect(() => {
      const { id } = this.account();
      if (this.shownId && this.shownId !== id) this.arrive();
      this.shownId = id;
    });
  }

  private arrive() {
    this.flipped.set(false);
    if (this.scene.isCalm) return;
    this.holder().nativeElement.animate?.(ARRIVAL, { duration: 850, easing: 'cubic-bezier(.22, 1, .36, 1)' });
  }
}
