import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { environment } from '../../environments/environment';
import { TelegramLink } from './telegram-link';

describe('TelegramLink', () => {
  const url = `${environment.gatewayUrl}/CREDIT-SERVICE/telegram/code`;
  let fixture: ComponentFixture<TelegramLink>;
  let backend: HttpTestingController;

  beforeEach(async () => {
    TestBed.configureTestingModule({
      imports: [TelegramLink],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    fixture = TestBed.createComponent(TelegramLink);
    backend = TestBed.inject(HttpTestingController);
    await fixture.whenStable();
    fixture.nativeElement.querySelector('button').click();
  });

  const expiresIn = (ms: number) => new Date(Date.now() + ms).toISOString();

  it('affiche la commande à envoyer au bot', async () => {
    const request = backend.expectOne(url);
    expect(request.request.method).toBe('POST');
    request.flush({ code: '012345', expiresAt: expiresIn(300_000) });
    await fixture.whenStable();

    expect(fixture.nativeElement.textContent).toContain('/lier 012345');
  });

  it('retire le code quand il expire', async () => {
    backend.expectOne(url).flush({ code: '012345', expiresAt: expiresIn(20) });
    await new Promise((resolve) => setTimeout(resolve, 60));
    await fixture.whenStable();

    expect(fixture.nativeElement.textContent).not.toContain('012345');
    expect(fixture.nativeElement.textContent).toContain('Le code a expiré');
  });

  it('affiche un message quand le service ne répond pas', async () => {
    backend.expectOne(url).flush(null, { status: 503, statusText: 'Service Unavailable' });
    await fixture.whenStable();

    expect(fixture.nativeElement.textContent).toContain('Impossible de créer un code');
  });
});
