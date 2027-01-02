import { Component, inject, signal } from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { httpResource } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { environment } from '../../../environments/environment';
import { RibbonScene } from '../../services/ribbon-scene';

interface CreditStats {
  pending: number;
  accepted: number;
  refused: number;
  averageDelayHours: number;
}
// @ts-ignore
@Component({
  imports: [DecimalPipe, FormsModule],
  selector: 'app-dashboard',
  styles: `
    .page {
      padding-block: 72px;
    }

    .filters {
      display: flex;
      flex-wrap: wrap;
      align-items: end;
      gap: 16px;
      margin-block: 28px;
    }

    label {
      display: grid;
      gap: 6px;
    }

    input {
      min-height: 50px;
      padding: 0 16px;
      border: 1px solid var(--eb-line);
      border-radius: 16px;
    }

    .stats {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
      gap: 16px;
    }

    .stats strong {
      display: block;
      font-size: 44px;
      font-weight: 400;
    }
  `,
  template: `
    <section class="eb-wrap page">
      <h1 class="eb-title">Tableau de bord</h1>
      <div class="filters">
        <label>Du <input [(ngModel)]="from" type="date"/></label>
        <label>Au <input [(ngModel)]="to" type="date"/></label>
        <button (click)="stats.reload()" class="eb-btn" type="button">Actualiser</button>
      </div>
      @if (stats.error()) {
        <p role="alert">Impossible de charger les statistiques. Vérifiez les dates ou réessayez.</p>
      } @else if (stats.hasValue()) {
        <div class="stats">
          <div class="eb-tile"><strong>{{ stats.value().pending }}</strong> En attente</div>
          <div class="eb-tile"><strong>{{ stats.value().accepted }}</strong> Acceptées</div>
          <div class="eb-tile"><strong>{{ stats.value().refused }}</strong> Refusées</div>
          <div class="eb-tile">
            <strong>{{ stats.value().averageDelayHours | number: '1.0-1' }} h</strong> Délai moyen
          </div>
        </div>
      } @else {
        <p class="eb-soft">Chargement…</p>
      }
    </section>
  `,
  standalone: true
})
export class Dashboard {
  protected from = signal('');
  protected to = signal('');

  // La requête repart toute seule quand une date change
  protected stats = httpResource<CreditStats>(() => {
    const params: Record<string, string> = {};
    if (this.from()) params['from'] = this.from();
    if (this.to()) params['to'] = this.to();
    return { url: `${environment.gatewayUrl}/DATA-ANALYTICS-SERVICE/analytics/credits`, params };
  });

  constructor() {
    inject(RibbonScene).use(() => ({ page: 'accounts', palette: 'current' }));
  }
}
