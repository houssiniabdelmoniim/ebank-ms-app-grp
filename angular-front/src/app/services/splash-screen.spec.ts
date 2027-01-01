import { TestBed } from '@angular/core/testing';
import { vi } from 'vitest';
import { RibbonScene } from './ribbon-scene';
import { SplashScreen } from './splash-screen';

describe('SplashScreen', () => {
  const animate = vi.fn(() => ({ finished: Promise.resolve() }));

  beforeEach(() => {
    Object.assign(Element.prototype, { animate, getAnimations: () => [] });
    document.body.insertAdjacentHTML(
      'beforeend',
      '<div id="splash"><div class="ground"></div><svg></svg></div><header><app-logo></app-logo></header>',
    );
  });

  afterEach(() => {
    document.querySelectorAll('#splash, header').forEach((element) => element.remove());
    Reflect.deleteProperty(Element.prototype, 'animate');
    Reflect.deleteProperty(Element.prototype, 'getAnimations');
    animate.mockClear();
  });

  async function leave(isCalm: boolean) {
    TestBed.configureTestingModule({ providers: [{ provide: RibbonScene, useValue: { isCalm, unfold: vi.fn() } }] });
    await TestBed.inject(SplashScreen).leaveWhenReady();
  }

  it("laisse la place à l'application et rend son logo au menu", async () => {
    await leave(false);

    expect(document.getElementById('splash')).toBeNull();
    expect(document.querySelector<HTMLElement>('app-logo')!.style.visibility).toBe('');
  });

  it('disparaît en fondu quand les animations sont réduites', async () => {
    await leave(true);

    expect(document.getElementById('splash')).toBeNull();
    expect(animate).toHaveBeenCalledOnce();
  });
});
