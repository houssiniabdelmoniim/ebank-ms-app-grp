import {Component, signal} from '@angular/core';
import {DatePipe} from '@angular/common';
import {httpResource} from '@angular/common/http';
import {environment} from '../../environments/environment';
import {Releve} from '../model/releve.model';

const AMOUNT = new Intl.NumberFormat('fr-FR', {minimumFractionDigits: 2, maximumFractionDigits: 2});
const MONTH = new Intl.DateTimeFormat('fr-FR', {month: 'long', year: 'numeric'});

@Component({
  imports: [
    DatePipe
  ],
  selector: 'app-releves',
  styleUrl: './releves.css',
  templateUrl: './releves.html',
})
export class Releves {
  private readonly url = `${environment.gatewayUrl}/RELEVES-SERVICE/releves/me`;

  // Le relevé ouvert, ou undefined pour afficher la liste
  protected selectedId = signal<number | undefined>(undefined);
  protected releves = httpResource<Releve[]>(() => this.url);
  // Aucune requête tant que l'url est undefined
  protected releve = httpResource<Releve>(() =>
    this.selectedId() === undefined ? undefined : `${this.url}/${this.selectedId()}`
  );

  protected formatMonth(month: string) {
    return MONTH.format(new Date(`${month}-01T00:00:00`));
  }

  protected formatAmount(amount: number) {
    return AMOUNT.format(amount);
  }

  protected formatType(type: string) {
    return type === 'SAVING-ACCOUNT' ? 'Compte épargne' : 'Compte courant';
  }
}
