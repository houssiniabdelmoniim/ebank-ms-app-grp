import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { RibbonScene } from '../services/ribbon-scene';
import { Forbidden } from './forbidden';

describe('Forbidden', () => {
  it('explique le refus et propose de revenir aux comptes', async () => {
    TestBed.configureTestingModule({ imports: [Forbidden], providers: [provideRouter([])] });
    const fixture = TestBed.createComponent(Forbidden);
    await fixture.whenStable();
    const page: HTMLElement = fixture.nativeElement;

    expect(page.querySelector('h1')?.textContent).toContain('Accès refusé');
    expect(page.querySelector('a')?.getAttribute('href')).toBe('/accounts');
    expect(TestBed.inject(RibbonScene).view()?.palette).toBe('refused');
  });
});
