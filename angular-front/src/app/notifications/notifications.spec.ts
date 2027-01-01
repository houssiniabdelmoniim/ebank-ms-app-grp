import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { environment } from '../../environments/environment';
import { Notifications } from './notifications';

describe('Notifications', () => {
  const url = `${environment.gatewayUrl}/NOTIFICATION-SERVICE/notifications/me`;
  let fixture: ComponentFixture<Notifications>;
  let backend: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [Notifications],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    fixture = TestBed.createComponent(Notifications);
    backend = TestBed.inject(HttpTestingController);
    TestBed.tick();
  });

  it('affiche la décision et son motif', async () => {
    backend.expectOne(url).flush([
      { id: 1, reference: 'CR-1', status: 'REFUSED', reason: 'Revenus insuffisants', decidedAt: '2027-01-01T15:00:00Z' },
    ]);
    await fixture.whenStable();

    const text = fixture.nativeElement.textContent;
    expect(text).toContain('CR-1');
    expect(text).toContain('refusée');
    expect(text).toContain('Revenus insuffisants');
  });

  it('filtre les décisions et compte les demandes acceptées', async () => {
    backend.expectOne(url).flush([
      { id: 1, reference: 'CR-1', status: 'REFUSED', decidedAt: '2027-01-01T15:00:00Z' },
      { id: 2, reference: 'CR-2', status: 'ACCEPTED', decidedAt: '2027-01-02T15:00:00Z' },
    ]);
    await fixture.whenStable();
    const page: HTMLElement = fixture.nativeElement;
    expect(page.querySelector('.ring')?.textContent).toContain('1sur 2');

    page.querySelectorAll<HTMLButtonElement>('.eb-tabs button')[1].click();
    await fixture.whenStable();
    expect(page.querySelector('h1')?.textContent).toContain('accepté');
    expect(page.querySelector('.eb-rows')?.textContent).not.toContain('CR-1');
  });

  it('affiche un message quand le service ne répond pas', async () => {
    backend.expectOne(url).flush(null, { status: 503, statusText: 'Service Unavailable' });
    await fixture.whenStable();

    expect(fixture.nativeElement.textContent).toContain('Impossible de charger vos notifications');
  });
});
