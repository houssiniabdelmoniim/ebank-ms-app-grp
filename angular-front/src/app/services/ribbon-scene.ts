import { DestroyRef, effect, inject, Service, signal } from '@angular/core';
import { PaletteName, PALETTES } from '../design/palettes';
import { SilkPainter, toRgb } from '../design/silk-painter';

export type RibbonPage = 'accounts' | 'assistant' | 'notifications';

export interface RibbonView {
  page: RibbonPage;
  palette: PaletteName;
}

export interface RibbonFrame {
  time: number;
  flow: number;
  open: number;
  palette: string[];
  pointer: number[];
  speed: number;
  // Part du chemin à parcourir pendant cette image, pour adoucir les changements
  ease: number;
}

type Draw = (frame: RibbonFrame) => void;

const CALM_QUERY = '(prefers-reduced-motion: reduce)';

@Service()
export class RibbonScene {
  readonly painter = new SilkPainter();
  readonly busy = signal(false);
  readonly view = signal<RibbonView | null>(null);

  private draws = new Map<Element, { draw: Draw; visible: boolean }>();
  private calm = window.matchMedia?.(CALM_QUERY);
  private frame = 0;
  private time = 4;
  private speed = 1;
  private open = 0.62;
  private flow = 0;
  private flowTarget = 0;
  private pointer = [0, 0];
  private pointerTarget = [0, 0];
  private tint = PALETTES.current.map(toRgb);
  private observer?: IntersectionObserver;

  constructor() {
    if (!this.painter.ready) return;
    this.observer = new IntersectionObserver((entries) => {
      entries.forEach((entry) => {
        const item = this.draws.get(entry.target);
        if (item) item.visible = entry.isIntersecting;
      });
      this.wake();
    });
    window.addEventListener('pointermove', (event) => {
      if (event.pointerType === 'touch') return;
      this.pointerTarget = [(event.clientX / innerWidth) * 2 - 1, (event.clientY / innerHeight) * 2 - 1];
    });
    window.addEventListener('resize', () => this.wake());
    this.calm?.addEventListener('change', () => this.wake());
  }

  get isCalm() {
    return !!this.calm?.matches;
  }

  // À appeler dans le constructeur d'une page pour afficher le ruban derrière elle
  use(view: () => RibbonView) {
    let current: RibbonView;
    effect(() => {
      current = view();
      this.view.set(current);
      this.pulse();
    });
    inject(DestroyRef).onDestroy(() => {
      if (this.view() === current) this.view.set(null);
    });
  }

  connect(element: Element, draw: Draw) {
    if (!this.observer) return () => {};
    this.draws.set(element, { draw, visible: true });
    this.observer.observe(element);
    this.wake();
    return () => {
      this.observer?.unobserve(element);
      this.draws.delete(element);
    };
  }

  pulse() {
    this.flowTarget += 1.6;
    this.wake();
  }

  unfold() {
    this.open = 0.15;
    this.pulse();
  }

  wake() {
    if (this.frame || !this.observer) return;
    let before = performance.now();
    const step = (now: number) => {
      const seconds = Math.min(0.05, (now - before) / 1000);
      before = now;
      this.advance(seconds);
      const visible = [...this.draws.values()].filter((item) => item.visible);
      const palette = this.tint.map(toHex);
      visible.forEach(({ draw }) =>
        draw({
          time: this.time,
          flow: this.flow,
          open: this.open,
          palette,
          pointer: this.pointer,
          speed: this.speed,
          ease: this.ease(seconds, 2.4),
        }),
      );
      this.frame = visible.length && !this.isCalm ? requestAnimationFrame(step) : 0;
    };
    this.frame = requestAnimationFrame(step);
  }

  private advance(seconds: number) {
    const move = (value: number, target: number, rate: number) =>
      value + (target - value) * this.ease(seconds, rate);
    const target = PALETTES[this.view()?.palette ?? 'current'].map(toRgb);

    this.speed = move(this.speed, this.busy() ? 3.4 : 1, 3);
    if (!this.isCalm) this.time += seconds * this.speed;
    this.open = move(this.open, 1, 1.7);
    this.flow = move(this.flow, this.flowTarget, 2.4);
    this.pointer = this.pointer.map((value, i) => move(value, this.pointerTarget[i], 5));
    this.tint = this.tint.map((color, i) => color.map((value, j) => move(value, target[i][j], 6)));
  }

  private ease(seconds: number, rate: number) {
    return this.isCalm ? 1 : 1 - Math.exp(-seconds * rate);
  }
}

function toHex(color: number[]) {
  return '#' + color.map((value) => Math.round(value).toString(16).padStart(2, '0')).join('');
}
