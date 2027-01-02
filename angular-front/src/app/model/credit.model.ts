export type CreditStatus = 'PENDING' | 'ACCEPTED' | 'REFUSED';

export interface CreditRequest {
  reference: string;
  amount: number;
  durationMonths: number;
  channel: 'ANGULAR' | 'TELEGRAM';
  status: CreditStatus;
  reason?: string | null;
  requestedAt: string;
  decidedAt?: string | null;
}

// Mêmes limites que credit-service, qui les vérifie toujours de son côté
export const CREDIT_LIMITS = { minAmount: 1000, maxAmount: 1000000, minMonths: 6, maxMonths: 120 };

// Arrêts des curseurs : plus serrés pour les petits montants
export const AMOUNT_STOPS = [...range(1000, 10000, 1000), ...range(15000, 100000, 5000), ...range(125000, 1000000, 25000)];
export const MONTH_STOPS = range(CREDIT_LIMITS.minMonths, CREDIT_LIMITS.maxMonths, 1);

function range(from: number, to: number, step: number) {
  return Array.from({ length: (to - from) / step + 1 }, (_, i) => from + i * step);
}

// Taux d'exemple pour l'estimation : le vrai taux serait fixé par la banque
export const EXAMPLE_YEARLY_RATE = 0.05;

// Mensualité constante : chaque mois, le client rembourse une part du montant et les intérêts du mois
export function monthlyPayment(amount: number, months: number, yearlyRate = EXAMPLE_YEARLY_RATE) {
  const rate = yearlyRate / 12;
  if (rate === 0) return amount / months;
  return (amount * rate) / (1 - (1 + rate) ** -months);
}

// Ce qu'il reste à rembourser, sans les intérêts, au début de chaque année
export function remainingByYear(amount: number, months: number, yearlyRate = EXAMPLE_YEARLY_RATE) {
  const rate = yearlyRate / 12;
  const payment = monthlyPayment(amount, months, yearlyRate);
  return Array.from({ length: Math.ceil(months / 12) }, (_, year) => {
    const paid = year * 12;
    if (rate === 0) return amount - payment * paid;
    const growth = (1 + rate) ** paid;
    return amount * growth - (payment * (growth - 1)) / rate;
  });
}
