import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { environment } from '../../../environments/environment';
import { CreditRequest } from '../../model/credit.model';
import { CreditList } from './client-list';

describe('CreditList', () => {
  const url = `${environment.gatewayUrl}/CREDIT-SERVICE/credits`;
  const pending: CreditRequest = {
    reference: 'CR-1', amount: 50000, durationMonths: 24, channel: 'TELEGRAM',
    status: 'PENDING', requestedAt: '2027-01-02T10:00:00Z',
  };
  let fixture: ComponentFixture<CreditList>;
  let page: HTMLElement;
  let backend: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [CreditList],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    fixture = TestBed.createComponent(CreditList);
    page = fixture.nativeElement;
    backend = TestBed.inject(HttpTestingController);
    TestBed.tick();
  });

  async function answer(credits: CreditRequest[]) {
    backend.expectOne(url).flush(credits);
    await fixture.whenStable();
  }

  it('affiche les demandes des clients', async () => {
    await answer([pending]);

    expect(page.querySelector('.request')?.textContent).toContain('CR-1');
    expect(page.querySelector('.request')?.textContent).toContain('En attente');
  });

  async function choose(reason: string) {
    page.querySelector<HTMLButtonElement>('.request')!.click();
    await fixture.whenStable();
    const field = page.querySelector<HTMLTextAreaElement>('#reason')!;
    field.value = reason;
    field.dispatchEvent(new Event('input'));
    await fixture.whenStable();
    return page.querySelectorAll<HTMLButtonElement>('.actions button');
  }

  it('refuse une décision sans motif', async () => {
    await answer([pending]);
    const [accept, refuse] = await choose('   ');

    expect(accept.disabled).toBe(true);
    expect(refuse.disabled).toBe(true);
  });

  it('envoie la décision et son motif, puis recharge la liste', async () => {
    await answer([pending]);
    const [accept] = await choose(' Dossier complet ');
    accept.click();

    const request = backend.expectOne(`${url}/CR-1/decision`);
    expect(request.request.method).toBe('PUT');
    expect(request.request.body).toEqual({ status: 'ACCEPTED', reason: 'Dossier complet' });
    request.flush({});
    TestBed.tick();
    await answer([{ ...pending, status: 'ACCEPTED', reason: 'Dossier complet' }]);

    expect(page.textContent).toContain('Motif : Dossier complet');
    expect(page.querySelector('.actions')).toBeNull();
  });

  it('explique quand un autre conseiller a déjà décidé', async () => {
    await answer([pending]);
    const [, refuse] = await choose('Revenus insuffisants');
    refuse.click();
    backend.expectOne(`${url}/CR-1/decision`).flush({ detail: 'Demande déjà traitée' }, { status: 409, statusText: 'Conflict' });
    TestBed.tick();
    await answer([{ ...pending, status: 'ACCEPTED', reason: 'Dossier complet' }]);

    expect(page.querySelector('[role="alert"]')?.textContent).toContain('Demande déjà traitée');
  });
});
