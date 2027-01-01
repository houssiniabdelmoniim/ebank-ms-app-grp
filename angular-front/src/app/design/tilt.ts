import { afterNextRender, DestroyRef, Directive, ElementRef, inject, input } from '@angular/core';
import { RibbonScene } from '../services/ribbon-scene';

const HORIZONTAL_SWING = 16;
const VERTICAL_SWING = 10;

@Directive({
  selector: '[appTilt]',
  host: { '[style.transform]': 'transform(0, 0, 0)' },
})
export class Tilt {
  // Angles de repos en degrés : avant-arrière, gauche-droite, puis rotation à plat
  readonly appTilt = input.required<number[]>();

  constructor() {
    const scene = inject(RibbonScene);
    const element = inject<ElementRef<HTMLElement>>(ElementRef).nativeElement;
    const destroyRef = inject(DestroyRef);
    afterNextRender(() => {
      const disconnect = scene.connect(element, ({ time, pointer: [x, y] }) => {
        element.style.transform = this.transform(x, y, scene.isCalm ? 0 : Math.sin(time * 0.9) * 7);
        element.style.setProperty('--light-x', `${50 + x * 45}%`);
        element.style.setProperty('--light-y', `${30 + y * 45}%`);
      });
      destroyRef.onDestroy(disconnect);
    });
  }

  protected transform(x: number, y: number, lift: number) {
    const [front, side, flat] = this.appTilt();
    const angles = [front - y * VERTICAL_SWING, side + x * HORIZONTAL_SWING].map((angle) => angle.toFixed(2));
    return `translateY(${lift.toFixed(2)}px) rotateX(${angles[0]}deg) rotateY(${angles[1]}deg) rotateZ(${flat}deg)`;
  }
}
