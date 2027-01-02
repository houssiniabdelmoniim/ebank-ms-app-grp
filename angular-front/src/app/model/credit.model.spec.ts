import { AMOUNT_STOPS, CREDIT_LIMITS, MONTH_STOPS, monthlyPayment, remainingByYear } from './credit.model';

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

describe('arrêts des curseurs', () => {
  it.each([
    [AMOUNT_STOPS, CREDIT_LIMITS.minAmount, CREDIT_LIMITS.maxAmount],
    [MONTH_STOPS, CREDIT_LIMITS.minMonths, CREDIT_LIMITS.maxMonths],
  ])('vont de la plus petite à la plus grande valeur autorisée', (stops, min, max) => {
    expect(stops[0]).toBe(min);
    expect(stops.at(-1)).toBe(max);
    expect([...stops].sort((a, b) => a - b)).toEqual(stops);
  });
});

describe('remainingByYear', () => {
  it('commence au montant demandé, puis baisse chaque année', () => {
    const remaining = remainingByYear(50000, 36);

    expect(remaining.length).toBe(3);
    expect(remaining[0]).toBe(50000);
    expect(remaining[1]).toBeGreaterThan(remaining[2]);
  });

  it('suit le calcul mois par mois', () => {
    let remaining = 50000;
    for (let month = 0; month < 12; month++) remaining = remaining * (1 + 0.05 / 12) - monthlyPayment(50000, 24);

    expect(remainingByYear(50000, 24)[1]).toBeCloseTo(remaining, 4);
  });

  it('partage le montant quand le taux est nul', () => {
    expect(remainingByYear(24000, 24, 0)).toEqual([24000, 12000]);
  });
});
