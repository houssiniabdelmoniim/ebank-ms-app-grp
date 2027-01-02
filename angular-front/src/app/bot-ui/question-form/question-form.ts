import { Component, DestroyRef, effect, inject, input, output, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RibbonScene } from '../../services/ribbon-scene';

const LETTER_DELAY = 45;
const READING_DELAY = 2600;

@Component({
  imports: [FormsModule],
  selector: 'app-question-form',
  styleUrl: './question-form.css',
  template: `
    <form (ngSubmit)="send()">
      <input
        [(ngModel)]="question"
        [placeholder]="placeholder()"
        type="text"
        name="question"
        aria-label="Votre question"
        autocomplete="off"
      />
      <button [disabled]="disabled()" type="submit" aria-label="Envoyer">
        <i class="bi bi-arrow-up"></i>
      </button>
    </form>
  `,
})
export class QuestionForm {
  readonly disabled = input(false);
  // Exemples écrits lettre par lettre dans le champ vide
  readonly examples = input<string[]>([]);
  readonly asked = output<string>();

  protected question = signal('');
  protected placeholder = signal('Votre question');
  private timer?: ReturnType<typeof setTimeout>;

  constructor() {
    const scene = inject(RibbonScene);
    effect(() => {
      const examples = this.examples();
      clearTimeout(this.timer);
      if (examples.length && !scene.isCalm) this.type(examples, 0, 1);
    });
    inject(DestroyRef).onDestroy(() => clearTimeout(this.timer));
  }

  protected send() {
    const question = this.question().trim();
    if (!question || this.disabled()) return;
    this.asked.emit(question);
    this.question.set('');
  }

  private type(examples: string[], index: number, length: number) {
    const example = examples[index % examples.length];
    this.placeholder.set(example.slice(0, length));
    const done = length >= example.length;
    this.timer = setTimeout(
      () => (done ? this.type(examples, index + 1, 1) : this.type(examples, index, length + 1)),
      done ? READING_DELAY : LETTER_DELAY,
    );
  }
}
