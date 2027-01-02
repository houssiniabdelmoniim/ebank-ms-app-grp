import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { RibbonScene } from '../services/ribbon-scene';

@Component({
  imports: [RouterLink],
  selector: 'app-forbidden',
  styleUrl: './forbidden.css',
  template: `
    <section class="eb-wrap message">
      <h1 class="eb-title eb-up">Accès refusé</h1>
      <p class="eb-soft eb-up eb-late">Votre compte ne permet pas d'ouvrir cette page.</p>
      <a class="eb-btn eb-btn-main eb-up eb-late" routerLink="/accounts">Revenir aux comptes</a>
    </section>
  `,
})
export class Forbidden {
  constructor() {
    inject(RibbonScene).use(() => ({ page: 'notifications', palette: 'refused' }));
  }
}
