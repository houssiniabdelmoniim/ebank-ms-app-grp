import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { environment } from '../../../environments/environment';
import { Dashboard } from './dashboard';

describe('Dashboard', () => {
  const url = `${environment.gatewayUrl}/DATA-ANALYTICS-SERVICE/analytics/credits`;
  let fixture: ComponentFixture<Dashboard>;
  let page: HTMLElement;
  let backend: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [Dashboard],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    fixture = TestBed.createComponent(Dashboard);
    page = fixture.nativeElement;
    backend = TestBed.inject(HttpTestingController);
    TestBed.tick();
  });

  it('affiche les statistiques', async () => {
    backend.expectOne(url).flush({ pending: 4, accepted: 2, refused: 1, averageDelayHours: 3 });
    await fixture.whenStable();

    const numbers = [...page.querySelectorAll('strong')].map((element) => element.textContent?.trim());
    expect(numbers).toEqual(['4', '2', '1', '3 h']);
  });

  it('demande la période choisie', async () => {
    backend.expectOne(url).flush({ pending: 0, accepted: 0, refused: 0, averageDelayHours: 0 });
    await fixture.whenStable();
    const from = page.querySelector<HTMLInputElement>('input[type="date"]')!;
    from.value = '2027-01-01';
    from.dispatchEvent(new Event('input'));
    TestBed.tick();

    backend.expectOne(`${url}?from=2027-01-01`).flush({ pending: 1, accepted: 0, refused: 0, averageDelayHours: 0 });
  });

  it('signale une erreur', async () => {
    backend.expectOne(url).flush(null, { status: 503, statusText: 'Service Unavailable' });
    await fixture.whenStable();

    expect(page.querySelector('[role="alert"]')?.textContent).toContain('Impossible de charger les statistiques');
  });
});
