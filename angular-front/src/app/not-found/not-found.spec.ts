import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { routes } from '../app.routes';

describe('NotFound', () => {
  async function open(path: string) {
    TestBed.configureTestingModule({ providers: [provideRouter(routes)] });
    const harness = await RouterTestingHarness.create(path);
    return harness.routeNativeElement!;
  }

  it('affiche la page introuvable pour une adresse inconnue', async () => {
    const page = await open('/nimporte-quoi');

    expect(page.querySelector('h1')?.textContent).toContain('Page introuvable');
    expect(page.querySelector('a')?.getAttribute('href')).toBe('/accounts');
  });

  it('ne remplace pas les autres pages', async () => {
    const page = await open('/acces-refuse');

    expect(page.querySelector('h1')?.textContent).toContain('Accès refusé');
  });
});
