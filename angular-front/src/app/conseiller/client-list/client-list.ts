import { Component, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { HttpClient, HttpErrorResponse, httpResource } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { environment } from '../../../environments/environment';
import { formatAmount } from '../../model/account.model';
import { CreditRequest } from '../../model/credit.model';
import { RibbonScene } from '../../services/ribbon-scene';

const STATUS = { PENDING: 'En attente', ACCEPTED: 'Acceptée', REFUSED: 'Refusée' };
// @ts-ignore
@Component({
  imports: [DatePipe, FormsModule],
  selector: 'app-credit-list',
  styleUrl: './credit-list.css',
  templateUrl: './client-list.html',
  standalone: true
})
export class CreditList {
  private http = inject(HttpClient);
  private url = `${environment.gatewayUrl}/CREDIT-SERVICE/credits`;

  protected readonly status = STATUS;
  protected readonly formatAmount = formatAmount;

  protected credits = httpResource<CreditRequest[]>(() => this.url);
  protected all = computed(() => (this.credits.hasValue() ? this.credits.value() : []));
  protected selectedReference = signal('');
  protected selected = computed(() => this.all().find((c) => c.reference === this.selectedReference()));
  protected reason = signal('');
  protected sending = signal(false);
  protected error = signal('');

  constructor() {
    inject(RibbonScene).use(() => ({ page: 'notifications', palette: 'current' }));
  }

  protected select(reference: string) {
    this.selectedReference.set(reference);
    this.reason.set('');
    this.error.set('');
  }

  protected decide(status: 'ACCEPTED' | 'REFUSED') {
    const credit = this.selected();
    const reason = this.reason().trim();
    if (!credit || !reason || this.sending()) return;
    this.sending.set(true);
    this.error.set('');
    this.http.put(`${this.url}/${credit.reference}/decision`, { status, reason }).subscribe({
      next: () => {
        this.sending.set(false);
        this.credits.reload();
      },
      error: (response: HttpErrorResponse) => {
        this.sending.set(false);
        this.error.set(response.error?.detail ?? 'La décision n’a pas été enregistrée. Réessayez.');
        // 409 : un autre conseiller a déjà décidé, on recharge la liste
        if (response.status === 409) this.credits.reload();
      },
    });
  }

}
