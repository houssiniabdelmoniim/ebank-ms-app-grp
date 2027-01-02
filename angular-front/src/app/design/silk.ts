import { afterNextRender, Component, DestroyRef, ElementRef, inject, input, viewChild } from '@angular/core';
import { RibbonFrame, RibbonScene } from '../services/ribbon-scene';
import { PaletteName, PALETTES } from './palettes';

@Component({
  selector: 'app-silk',
  template: '<canvas #canvas aria-hidden="true"></canvas>',
  styles: `
    :host,
    canvas {
      position: absolute;
      inset: 0;
      width: 100%;
      height: 100%;
    }
  `,
})
export class Silk {
  // Sans palette, le tissu suit les couleurs du ruban de la page
  readonly palette = input<PaletteName>();
  readonly ground = input.required<string>();
  readonly shape = input.required<number[]>();
  readonly wide = input.required<number>();
  readonly offset = input(0);
  readonly moving = input(true);

  private scene = inject(RibbonScene);
  private canvas = viewChild.required<ElementRef<HTMLCanvasElement>>('canvas');
  private painted = false;

  constructor() {
    const destroyRef = inject(DestroyRef);
    afterNextRender(() => {
      const canvas = this.canvas().nativeElement;
      destroyRef.onDestroy(this.scene.connect(canvas, (frame) => this.draw(canvas, frame)));
    });
  }

  private draw(canvas: HTMLCanvasElement, frame: RibbonFrame) {
    const width = canvas.clientWidth * 2;
    const height = canvas.clientHeight * 2;
    const resized = canvas.width !== width || canvas.height !== height;
    if (this.painted && !this.moving() && !resized) return;
    if (resized) {
      canvas.width = width;
      canvas.height = height;
    }
    this.painted = width > 0;

    const palette = this.palette();
    const [x, ...position] = this.shape();
    const [pointerX, pointerY] = frame.pointer;
    this.scene.painter.paint(canvas, {
      time: frame.time + this.offset(),
      flow: frame.flow,
      open: 1,
      palette: palette ? PALETTES[palette] : frame.palette,
      ground: this.ground(),
      layers: [1, 0],
      shape: [(width / height) * x, ...position],
      wide: this.wide(),
      pull: [pointerX * 0.4, -pointerY * 0.4],
    });
  }
}
