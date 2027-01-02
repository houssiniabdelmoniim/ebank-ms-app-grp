import { TestBed } from '@angular/core/testing';
import { CreditCost } from './credit-cost';

describe('CreditCost', () => {
  it('additionne le montant demandé et les intérêts', async () => {
    const fixture = TestBed.createComponent(CreditCost);
    fixture.componentRef.setInput('amount', 50000);
    fixture.componentRef.setInput('months', 24);
    await fixture.whenStable();
    const values = [...fixture.nativeElement.querySelectorAll('dd')].map((value) =>
      value.textContent.replace(/\s/g, ' ').trim(),
    );

    expect(values).toEqual(['50 000,00', '2 645,67', '52 645,67']);
  });
});
