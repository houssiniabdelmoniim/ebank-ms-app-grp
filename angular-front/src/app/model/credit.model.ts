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

// Taux d'exemple pour l'estimation : le vrai taux serait fixé par la banque
export const EXAMPLE_YEARLY_RATE = 0.05;

// Mensualité constante : chaque mois, le client rembourse une part du montant et les intérêts du mois
export function monthlyPayment(amount: number, months: number, yearlyRate = EXAMPLE_YEARLY_RATE) {
  const rate = yearlyRate / 12;
  if (rate === 0) return amount / months;
  return (amount * rate) / (1 - (1 + rate) ** -months);
}
