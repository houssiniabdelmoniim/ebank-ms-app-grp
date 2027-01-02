import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { environment } from '../../../environments/environment';
import { CreditRequest } from '../../model/credit.model';
import { NewCredit } from './new-credit';

describe('NewCredit', () => {
  const url = `${environment.gatewayUrl}/CREDIT-SERVICE/credits`;
  const created: CreditRequest = {
    reference: 'CR-1', amount: 50000, durationMonths: 24, channel: 'ANGULAR',
    status: 'PENDING', requestedAt: '2027-01-02T10:00:00Z',
  };
  let fixture: ComponentFixture<NewCredit>;
  let page: HTMLElement;
  let backend: HttpTestingController;

  beforeEach(async () => {
    TestBed.configureTestingModule({
      imports: [NewCredit],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    });
    fixture = TestBed.createComponent(NewCredit);
    page = fixture.nativeElement;
    backend = TestBed.inject(HttpTestingController);
    await fixture.whenStable();
  });

  afterEach(() => backend.verify());

  async function fill(amount: string, months: string) {
    for (const [id, value] of [['amount', amount], ['months', months]]) {
      const input = page.querySelector<HTMLInputElement>(`#${id}`)!;
      input.value = value;
      input.dispatchEvent(new Event('input'));
    }
    page.querySelector('form')!.dispatchEvent(new Event('submit'));
    await fixture.whenStable();
  }

  async function click(label: string) {
    [...page.querySelectorAll('button')].find((button) => button.textContent?.includes(label))!.click();
    await fixture.whenStable();
  }

  it("montre un récapitulatif sans rien envoyer, puis la référence après l'accord", async () => {
    await fill('50000', '24');
    expect(page.textContent).toContain('Récapitulatif');
    expect(page.textContent).toContain('24 mois');
    expect(page.textContent).toContain('Mensualité estimée');
    backend.expectNone(url);

    await click('Confirmer');
    const request = backend.expectOne(url);
    expect(request.request.body).toEqual({ amount: 50000, durationMonths: 24 });
    request.flush(created, { status: 201, statusText: 'Created' });
    await fixture.whenStable();
    expect(page.querySelector('app-credit-card')?.textContent).toContain('CR-1');
    expect(page.querySelector('app-credit-progress')?.textContent).toContain('Demande déposée');
  });

  it.each([
    ['10', '24', 'montant entre'],
    ['', '24', 'montant entre'],
    ['1500.555', '24', 'deux décimales'],
    ['50000', '3', 'durée entre'],
    ['50000', '12.5', 'durée entre'],
  ])('refuse le montant « %s » avec la durée « %s »', async (amount, months, message) => {
    await fill(amount, months);

    expect(page.textContent).toContain(message);
    expect(page.textContent).not.toContain('Récapitulatif');
  });

  it('estime la mensualité pendant la saisie', async () => {
    const payment = page.querySelector('.payment')?.getAttribute('aria-label');
    expect(payment?.replace(/\s/g, ' ')).toContain('2 193,57');

    const amount = page.querySelector<HTMLInputElement>('#amount')!;
    amount.value = '';
    amount.dispatchEvent(new Event('input'));
    await fixture.whenStable();

    expect(page.textContent).toContain("s'affichera ici");
  });

  it('garde les valeurs quand le client veut modifier', async () => {
    await fill('50000', '24');
    await click('Modifier');

    expect(page.querySelector<HTMLInputElement>('#amount')!.value).toBe('50000');
  });

  it("n'envoie la demande qu'une fois", async () => {
    await fill('50000', '24');
    await click('Confirmer');
    await click('Envoi');

    backend.expectOne(url).flush(created);
  });

  it('affiche le message de credit-service', async () => {
    await fill('50000', '24');
    await click('Confirmer');
    backend.expectOne(url).flush({ detail: 'Le montant est refusé' }, { status: 400, statusText: 'Bad Request' });
    await fixture.whenStable();

    expect(page.querySelector('[role=alert]')?.textContent).toContain('Le montant est refusé');
  });

  it('conseille de vérifier avant de recommencer quand le service ne répond pas', async () => {
    await fill('50000', '24');
    await click('Confirmer');
    backend.expectOne(url).flush(null, { status: 503, statusText: 'Service Unavailable' });
    await fixture.whenStable();

    expect(page.querySelector('[role=alert]')?.textContent).toContain('Mes demandes');
  });
});
