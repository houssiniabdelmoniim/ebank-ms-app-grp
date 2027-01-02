export interface ReleveLine {
  operationDate: string;
  type: 'CREDIT' | 'DEBIT';
  amount: number;
  label: string;
}

export interface Releve {
  id: number;
  accountId: string;
  accountType: string;
  // Format AAAA-MM
  month: string;
  openingBalance: number;
  totalCredits: number;
  totalDebits: number;
  closingBalance: number;
  generatedAt: string;
  // Absent dans la liste, rempli dans le détail
  lines?: ReleveLine[] | null;
}
