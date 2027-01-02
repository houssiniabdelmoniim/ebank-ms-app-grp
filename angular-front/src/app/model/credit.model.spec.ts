import { monthlyPayment } from './credit.model';

describe('monthlyPayment', () => {
  it('calcule une mensualité constante avec les intérêts', () => {
    expect(monthlyPayment(50000, 24)).toBeCloseTo(2193.57, 2);
  });

  it('partage seulement le montant quand le taux est nul', () => {
    expect(monthlyPayment(12000, 12, 0)).toBe(1000);
  });

  it('rembourse tout le montant à la fin', () => {
    const payment = monthlyPayment(50000, 24);
    let remaining = 50000;
    for (let month = 0; month < 24; month++) remaining = remaining * (1 + 0.05 / 12) - payment;
    expect(remaining).toBeCloseTo(0, 4);
  });
});
