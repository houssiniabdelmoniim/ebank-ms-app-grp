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
