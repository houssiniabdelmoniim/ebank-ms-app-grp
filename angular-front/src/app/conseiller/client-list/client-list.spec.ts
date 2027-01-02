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

    expect(page.querySelector('.row')?.textContent).toContain('CR-1');
    expect(page.querySelector('.row')?.textContent).toContain('En attente');
  });
});
