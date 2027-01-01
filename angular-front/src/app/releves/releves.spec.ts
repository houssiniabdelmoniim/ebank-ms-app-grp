import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { environment } from '../../environments/environment';
import { Releve } from '../model/releve.model';
import { Releves } from './releves';

describe('Releves', () => {
  const url = `${environment.gatewayUrl}/RELEVES-SERVICE/releves/me`;
  const december: Releve = {
    id: 7,
    accountId: 'CPT-1-1',
    accountType: 'CURRENT-ACCOUNT',
    month: '2026-12',
    openingBalance: 1000,
    totalCredits: 500,
    totalDebits: 200.5,
    closingBalance: 1299.5,
    generatedAt: '2027-01-01T02:00:00Z',
  };
  let fixture: ComponentFixture<Releves>;
  let backend: HttpTestingController;
  // Les espaces de Intl (insécables) sont ramenés à des espaces simples
  const text = () => fixture.nativeElement.textContent.replace(/\s/g, ' ');

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [Releves],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    fixture = TestBed.createComponent(Releves);
    backend = TestBed.inject(HttpTestingController);
    TestBed.tick();
  });

  it('affiche la liste, puis le détail du relevé choisi', async () => {
    backend.expectOne(url).flush([december]);
    await fixture.whenStable();
    expect(text()).toContain('décembre 2026');
    expect(text()).toContain('1 299,50');

    fixture.nativeElement.querySelector('tbody button').click();
    TestBed.tick();
    backend.expectOne(`${url}/7`).flush({
      ...december,
      lines: [{ operationDate: '2026-12-05T10:00:00', type: 'DEBIT', amount: 200.5, label: 'Loyer' }],
    });
    await fixture.whenStable();

    expect(text()).toContain('Relevé de décembre 2026');
    expect(text()).toContain('05/12/2026');
    expect(text()).toContain('Loyer');
  });

  it("explique pourquoi la liste est vide", async () => {
    backend.expectOne(url).flush([]);
    await fixture.whenStable();

    expect(text()).toContain('Aucun relevé pour le moment');
  });

  it('affiche un message quand le service ne répond pas', async () => {
    backend.expectOne(url).flush(null, { status: 503, statusText: 'Service Unavailable' });
    await fixture.whenStable();

    expect(text()).toContain('Impossible de charger vos relevés');
  });
});
