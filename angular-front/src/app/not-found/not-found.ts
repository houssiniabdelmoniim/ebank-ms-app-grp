import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  imports: [RouterLink],
  selector: 'app-not-found',
  styleUrl: './not-found.css',
  template: `
    <section class="eb-wrap message">
      <h1 class="eb-title eb-up">Page introuvable</h1>
      <p class="eb-soft eb-up eb-late">Cette adresse n'existe pas ou a changé.</p>
      <a class="eb-btn eb-btn-main eb-up eb-late" routerLink="/accounts">Revenir aux comptes</a>
    </section>
  `,
})
export class NotFound {}
