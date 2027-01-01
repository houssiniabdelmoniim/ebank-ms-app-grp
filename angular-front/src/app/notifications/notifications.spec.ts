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

  it('affiche un message quand le service ne répond pas', async () => {
    backend.expectOne(url).flush(null, { status: 503, statusText: 'Service Unavailable' });
    await fixture.whenStable();

    expect(fixture.nativeElement.textContent).toContain('Impossible de charger vos notifications');
  });
});
