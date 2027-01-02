import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { environment } from '../../../environments/environment';
import { CreditRequest } from '../../model/credit.model';
import { MyCredits } from './my-credits';

describe('MyCredits', () => {
  const url = `${environment.gatewayUrl}/CREDIT-SERVICE/credits/me`;
  const pending: CreditRequest = {
    reference: 'CR-1', amount: 50000, durationMonths: 24, channel: 'ANGULAR',
    status: 'PENDING', requestedAt: '2027-01-02T10:00:00Z',
  };
  const refused: CreditRequest = {
    ...pending, reference: 'CR-2', channel: 'TELEGRAM', status: 'REFUSED',
    reason: 'Revenus insuffisants', decidedAt: '2027-01-02T12:00:00Z',
  };
  let fixture: ComponentFixture<MyCredits>;
  let page: HTMLElement;
  let backend: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [MyCredits],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    });
    fixture = TestBed.createComponent(MyCredits);
    page = fixture.nativeElement;
    backend = TestBed.inject(HttpTestingController);
    TestBed.tick();
  });

  async function answer(credits: CreditRequest[]) {
    backend.expectOne(url).flush(credits);
    await fixture.whenStable();
  }

  it('affiche les demandes avec leur statut', async () => {
    await answer([pending, refused]);

    expect(page.querySelector('h1')?.textContent).toContain('en attente');
    expect(page.querySelectorAll('.eb-row').length).toBe(2);
    expect(page.querySelector('.eb-rows')?.textContent).toContain('refusée');
  });

  it('montre le motif et le canal de la demande choisie', async () => {
    await answer([pending, refused]);
    page.querySelectorAll<HTMLButtonElement>('.eb-row')[1].click();
    await fixture.whenStable();

    expect(page.querySelector('.eb-hero')?.textContent).toContain('Revenus insuffisants');
    expect(page.querySelector('app-credit-card')?.textContent).toContain('CR-2');
    expect(page.querySelector('app-credit-progress')?.textContent).toContain('Telegram');
  });

  it('passe à la demande suivante, puis revient à la première', async () => {
    await answer([pending, refused]);
    const next = page.querySelector<HTMLButtonElement>('[aria-label="Demande suivante"]')!;

    next.click();
    await fixture.whenStable();
    expect(page.querySelector('.reference')?.textContent).toContain('CR-2');

    next.click();
    await fixture.whenStable();
    expect(page.querySelector('.reference')?.textContent).toContain('CR-1');
  });

  it('filtre par statut', async () => {
    await answer([pending, refused]);
    page.querySelectorAll<HTMLButtonElement>('.eb-tabs button')[3].click();
    await fixture.whenStable();

    expect(page.querySelector('.eb-rows')?.textContent).toContain('CR-2');
    expect(page.querySelector('.eb-rows')?.textContent).not.toContain('CR-1');
  });

  it('propose de faire une demande quand la liste est vide', async () => {
    await answer([]);

    expect(page.textContent).toContain('Aucune demande');
    expect(page.querySelector('a')?.getAttribute('href')).toBe('/credits/nouvelle-demande');
  });

  it('affiche un message quand le service ne répond pas', async () => {
    backend.expectOne(url).flush(null, { status: 503, statusText: 'Service Unavailable' });
    await fixture.whenStable();

    expect(page.textContent).toContain('Impossible de charger vos demandes');
  });
});
