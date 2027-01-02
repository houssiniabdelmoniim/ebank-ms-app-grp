import { ApplicationRef, inject, Service } from '@angular/core';
import { RibbonScene } from './ribbon-scene';

const MAX_WAIT = 8000;
const MAX_ENTRANCE = 2500;
const FLIGHT: KeyframeAnimationOptions = { duration: 900, easing: 'cubic-bezier(.45, 0, .1, 1)', fill: 'forwards' };
const FADE: KeyframeAnimationOptions = { duration: 200, fill: 'forwards' };
const CURTAIN = 'linear-gradient(105deg, #000 40%, transparent 60%)';

// L'écran de chargement est écrit dans index.html pour s'afficher avant le JavaScript
@Service()
export class SplashScreen {
  private app = inject(ApplicationRef);
  private scene = inject(RibbonScene);

  async leaveWhenReady() {
    const splash = document.getElementById('splash');
    if (!splash) return;

    const logo = splash.querySelector('svg')!;
    const ready = Promise.all([this.app.whenStable(), entranceOf(logo)]);
    await Promise.race([ready, wait(MAX_WAIT)]);

    splash.classList.add('leaving');
    if (this.scene.isCalm) await splash.animate({ opacity: 0 }, FADE).finished;
    else await this.flyToHeader(splash, logo);
    splash.remove();
  }

  // La redirection vers Keycloak quitte la page : sans cette attente, elle coupe le logo en plein mouvement
  async entrance() {
    const logo = document.querySelector('#splash svg');
    if (logo) await Promise.race([entranceOf(logo), wait(MAX_ENTRANCE)]);
  }

  private async flyToHeader(splash: HTMLElement, logo: SVGElement) {
    const target = document.querySelector<HTMLElement>('header app-logo')!;
    const from = logo.getBoundingClientRect();
    const to = target.getBoundingClientRect();
    const ground = splash.querySelector<HTMLElement>('.ground')!;
    ground.style.maskImage = CURTAIN;
    ground.style.maskSize = '300% 100%';

    target.style.visibility = 'hidden';
    this.scene.unfold();
    logo.style.transformOrigin = '0 0';
    const move = `translate(${to.x - from.x}px, ${to.y - from.y}px) scale(${to.width / from.width})`;
    await Promise.all([
      ground.animate({ maskPosition: ['0 0', '100% 0'] }, FLIGHT).finished,
      logo.animate({ transform: ['none', move] }, FLIGHT).finished,
    ]);
    target.style.visibility = '';
  }
}

function entranceOf(element: Element) {
  const entrance = element
    .getAnimations({ subtree: true })
    .filter((animation) => animation.effect?.getComputedTiming().endTime !== Infinity);
  return Promise.all(entrance.map((animation) => animation.finished));
}

function wait(delay: number) {
  return new Promise((resolve) => setTimeout(resolve, delay));
}
