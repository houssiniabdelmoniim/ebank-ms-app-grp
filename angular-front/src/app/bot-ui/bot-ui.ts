import { afterRenderEffect, Component, computed, DestroyRef, ElementRef, inject, signal, viewChild } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Location } from '@angular/common';
import { HttpClient, HttpDownloadProgressEvent, HttpEvent, HttpEventType } from '@angular/common/http';
import { Router } from '@angular/router';
import { finalize } from 'rxjs';
import { MarkdownComponent } from 'ngx-markdown';
import { environment } from '../../environments/environment';
import { Account, accountLabel, formatAmount, isSaving, shortId } from '../model/account.model';
import { AccountStore } from '../services/account-store';
import { AuthService } from '../services/auth';
import { RibbonScene } from '../services/ribbon-scene';
import { QuestionForm } from './question-form/question-form';

interface Message {
  text: string;
  mine: boolean;
}

const CUSTOMER_EXAMPLES = ['Quels sont mes comptes ?', 'Quel est mon solde total ?', 'Quel compte a le solde le plus élevé ?'];
const ADVISOR_EXAMPLES = [
  'Quels sont les comptes du client 1 ?',
  'Quel est le solde total du client 2 ?',
  'Quel compte a le solde le plus élevé ?',
];
const NO_ANSWER = "L'assistant ne répond pas. Réessayez dans un instant.";

@Component({
  imports: [MarkdownComponent, QuestionForm],
  selector: 'app-bot-ui',
  styleUrl: './bot-ui.css',
  templateUrl: './bot-ui.html',
})
export class BotUi {
  protected readonly advisor = inject(AuthService).hasRole('CONSEILLER');
  protected readonly examples = this.advisor ? ADVISOR_EXAMPLES : CUSTOMER_EXAMPLES;
  protected readonly accountLabel = accountLabel;
  protected readonly formatAmount = formatAmount;
  protected readonly isSaving = isSaving;
  protected readonly shortId = shortId;

  protected messages = signal<Message[]>([]);
  protected answer = signal('');
  protected scene = inject(RibbonScene);
  protected busy = this.scene.busy;
  // Les comptes cités dans une réponse s'affichent en dessous, avec un lien vers leur page
  protected conversation = computed(() =>
    this.messages().map((message) => ({ ...message, accounts: message.mine ? [] : this.citedAccounts(message.text) })),
  );

  private http = inject(HttpClient);
  private router = inject(Router);
  private store = inject(AccountStore);
  private destroyRef = inject(DestroyRef);
  private feed = viewChild.required<ElementRef<HTMLElement>>('feed');

  constructor() {
    this.scene.use(() => ({ page: 'assistant', palette: 'current' }));
    afterRenderEffect(() => {
      this.messages();
      this.answer();
      const feed = this.feed().nativeElement;
      feed.scrollTop = feed.scrollHeight;
    });

    // La question passe par l'historique : un lien piégé ne peut pas en envoyer une
    const question = (inject(Location).getState() as { question?: string } | null)?.question;
    if (question) {
      this.ask(question);
      this.router.navigate([], { replaceUrl: true });
    }
  }

  protected ask(question: string) {
    if (this.busy()) return;
    this.addMessage(question, true);
    this.busy.set(true);
    this.scene.pulse();
    this.http
      .get(`${environment.gatewayUrl}/EBANK-BOT/chatStream`, {
        params: { query: question },
        responseType: 'text',
        observe: 'events',
        reportProgress: true,
      })
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => {
          this.busy.set(false);
          this.answer.set('');
        }),
      )
      .subscribe({
        next: (event) => this.receive(event),
        error: () => this.addMessage(NO_ANSWER, false),
      });
  }

  protected open(account: Account) {
    this.store.select(account.id);
    this.router.navigate(['/accounts']);
  }

  private receive(event: HttpEvent<string>) {
    if (event.type === HttpEventType.DownloadProgress) {
      this.answer.set((event as HttpDownloadProgressEvent).partialText ?? '');
    } else if (event.type === HttpEventType.Response) {
      this.answer.set('');
      this.addMessage(event.body || NO_ANSWER, false);
    }
  }

  private addMessage(text: string, mine: boolean) {
    this.messages.update((messages) => [...messages, { text, mine }]);
  }

  private citedAccounts(text: string) {
    return this.store.accounts().filter((account) => text.includes(account.id));
  }
}
