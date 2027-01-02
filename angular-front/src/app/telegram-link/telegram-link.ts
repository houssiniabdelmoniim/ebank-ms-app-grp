import {Component, DestroyRef, inject, signal} from '@angular/core';
import {DatePipe} from '@angular/common';
import {HttpClient} from '@angular/common/http';
import {environment} from '../../environments/environment';
import {TelegramCode} from '../model/telegram-code.model';

@Component({
  imports: [
    DatePipe
  ],
  selector: 'app-telegram-link',
  styleUrl: './telegram-link.css',
  templateUrl: './telegram-link.html',
})
export class TelegramLink {
  private http = inject(HttpClient);
  private timer?: ReturnType<typeof setTimeout>;

  protected code = signal<TelegramCode | undefined>(undefined);
  protected loading = signal(false);
  protected expired = signal(false);
  protected failed = signal(false);

  constructor() {
    inject(DestroyRef).onDestroy(() => clearTimeout(this.timer));
  }

  protected createCode() {
    clearTimeout(this.timer);
    this.code.set(undefined);
    this.expired.set(false);
    this.failed.set(false);
    this.loading.set(true);

    this.http.post<TelegramCode>(`${environment.gatewayUrl}/CREDIT-SERVICE/telegram/code`, null).subscribe({
      next: code => {
        this.loading.set(false);
        this.code.set(code);
        // Un code expiré ne sert plus : on le retire de l'écran
        this.timer = setTimeout(() => {
          this.code.set(undefined);
          this.expired.set(true);
        }, new Date(code.expiresAt).getTime() - Date.now());
      },
      error: () => {
        this.loading.set(false);
        this.failed.set(true);
      },
    });
  }
}
