import { TestBed } from '@angular/core/testing';
import { CreditRequest } from '../../model/credit.model';
import { CreditProgress } from './credit-progress';

describe('CreditProgress', () => {
  const pending: CreditRequest = {
    reference: 'CR-1', amount: 50000, durationMonths: 24, channel: 'TELEGRAM',
    status: 'PENDING', requestedAt: '2027-01-02T10:00:00Z',
  };

  async function show(credit: CreditRequest) {
    const fixture = TestBed.createComponent(CreditProgress);
    fixture.componentRef.setInput('credit', credit);
    await fixture.whenStable();
    return fixture.nativeElement as HTMLElement;
  }

  it('montre une demande encore à l’étude', async () => {
    const progress = await show(pending);

    expect(progress.textContent).toContain('Depuis Telegram');
    expect(progress.textContent).toContain('En cours');
    expect(progress.querySelectorAll('.reached').length).toBe(1);
  });

  it('montre la décision du conseiller', async () => {
    const progress = await show({ ...pending, channel: 'ANGULAR', status: 'ACCEPTED', decidedAt: '2027-01-02T12:00:00Z' });

    expect(progress.textContent).toContain('Depuis le site');
    expect(progress.textContent).toContain('Demande acceptée');
    expect(progress.textContent).toContain('02/01/2027');
    expect(progress.querySelectorAll('.reached').length).toBe(2);
  });
});
