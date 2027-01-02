import { TestBed } from '@angular/core/testing';
import { CreditStatus } from '../../model/credit.model';
import { CreditCard } from './credit-card';

describe('CreditCard', () => {
  async function show(status: CreditStatus) {
    const fixture = TestBed.createComponent(CreditCard);
    fixture.componentRef.setInput('name', 'CR-1');
    fixture.componentRef.setInput('amount', 50000);
    fixture.componentRef.setInput('months', 24);
    fixture.componentRef.setInput('status', status);
    await fixture.whenStable();
    return fixture.nativeElement as HTMLElement;
  }

  it('affiche la référence, le montant et la durée', async () => {
    const card = await show('PENDING');

    expect(card.textContent).toContain('CR-1');
    expect(card.textContent).toContain('Sur 24 mois');
    expect(card.querySelector('.amount')?.getAttribute('aria-label')).toMatch(/^50\s000,00/);
  });

  it.each([
    ['PENDING', 'bi-hourglass-split', false],
    ['ACCEPTED', 'bi-check-lg', false],
    ['REFUSED', 'bi-x-lg', true],
  ] as const)('adapte la carte au statut %s', async (status, icon, refused) => {
    const card = await show(status);

    expect(card.querySelector('.seal')?.classList).toContain(icon);
    expect(!!card.querySelector('.refused')).toBe(refused);
  });
});
