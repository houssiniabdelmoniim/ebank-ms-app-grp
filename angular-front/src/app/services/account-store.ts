import { computed, Service, signal } from '@angular/core';
import { httpResource } from '@angular/common/http';
import { environment } from '../../environments/environment';
import { Account, isSaving } from '../model/account.model';

@Service()
export class AccountStore {
  private selectedId = signal('');

  readonly resource = httpResource<Account[]>(() => `${environment.gatewayUrl}/EBANK-SERVICE/accounts`);
  readonly accounts = computed(() => (this.resource.hasValue() ? this.resource.value() : []));
  readonly selected = computed(() => {
    const accounts = this.accounts();
    return (
      accounts.find((account) => account.id === this.selectedId()) ??
      accounts.find((account) => !isSaving(account)) ??
      accounts.at(0)
    );
  });

  select(id: string) {
    this.selectedId.set(id);
  }
}
