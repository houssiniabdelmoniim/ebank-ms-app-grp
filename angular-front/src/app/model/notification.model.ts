export interface CreditNotification {
  id: number;
  reference: string;
  status: 'ACCEPTED' | 'REFUSED';
  reason?: string;
  decidedAt: string;
}
