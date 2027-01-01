export interface Account {
  id: string;
  balance: number;
  createdAt?: string;
  type?: string;
  customerId?: number;
}

export function isSaving(account: Account) {
  return account.type === 'SAVING-ACCOUNT';
}

export function accountLabel(account: Account) {
  return isSaving(account) ? 'Compte épargne' : 'Compte courant';
}

export function shortId(account: Account) {
  return account.id.slice(0, 8);
}

export function formatAmount(amount: number) {
  return amount
    .toLocaleString('fr-FR', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
    .replace(/\u202f/g, '\u00a0');
}

export function totalBalance(accounts: Account[]) {
  return accounts.reduce((total, account) => total + account.balance, 0);
}
