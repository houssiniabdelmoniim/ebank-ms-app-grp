import { afterNextRender, Component, DestroyRef, ElementRef, inject, viewChild } from '@angular/core';
import { RibbonFrame, RibbonPage, RibbonScene } from '../services/ribbon-scene';

const MAX_PIXEL_RATIO = 1.5;

// x, y, inclinaison horizontale, inclinaison verticale, largeur
const WIDE_FORMS: Record<RibbonPage, number[]> = {
  accounts: [0.78, 0.56, 0.24, 0.6, 0.92],
  assistant: [0.84, 0.48, 0.4, 0.42, 0.98],
  notifications: [0.8, 0.5, 0.36, -0.42, 0.92],
};
const TALL_FORMS: Record<RibbonPage, number[]> = {
  accounts: [0.55, 0.4, 0.3, 0.2, 0.55],
  assistant: [0.5, 0.42, 0.34, -0.16, 0.6],
  notifications: [0.55, 0.42, 0.36, -0.2, 0.55],
};

@Component({
  selector: 'app-ribbon',
  template: '<canvas #canvas aria-hidden="true"></canvas>',
  styleUrl: './ribbon.css',
  host: { '[class.shown]': 'scene.view()' },
})
export class Ribbon {
  protected scene = inject(RibbonScene);
  private canvas = viewChild.required<ElementRef<HTMLCanvasElement>>('canvas');
  private form: number[] = [];
  private wasWide = false;

  constructor() {
    const destroyRef = inject(DestroyRef);
    afterNextRender(() => {
      const canvas = this.canvas().nativeElement;
      destroyRef.onDestroy(this.scene.connect(canvas, (frame) => this.draw(canvas, frame)));
    });
  }

  private draw(canvas: HTMLCanvasElement, frame: RibbonFrame) {
    const page = this.scene.view()?.page;
    if (!page) return;
    this.resize(canvas);

    const ratio = canvas.width / canvas.height;
    const wide = ratio > 1;
    const target = (wide ? WIDE_FORMS : TALL_FORMS)[page];
    const jump = !this.form.length || wide !== this.wasWide;
    this.form = jump ? target : this.form.map((value, i) => value + (target[i] - value) * frame.ease);
    this.wasWide = wide;

    const [x, y, slantX, slantY, width] = this.form;
    const [pointerX, pointerY] = frame.pointer;
    this.scene.painter.paint(canvas, {
      ...frame,
      layers: [2, 1, 0],
      shape: [ratio * x, y, slantX, slantY],
      wide: width * (1 + (frame.speed - 1) * 0.05 * Math.sin(frame.time * 1.6)),
      pull: [pointerX, -pointerY],
    });
  }

  private resize(canvas: HTMLCanvasElement) {
    const scale = Math.min(MAX_PIXEL_RATIO, window.devicePixelRatio);
    const width = Math.round(canvas.clientWidth * scale);
    const height = Math.round(canvas.clientHeight * scale);
    if (canvas.width === width && canvas.height === height) return;
    canvas.width = width;
    canvas.height = height;
  }
}
