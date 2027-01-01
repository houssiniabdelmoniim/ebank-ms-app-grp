import { TestBed } from '@angular/core/testing';
import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { environment } from '../../environments/environment';
import { AuthService } from '../services/auth';
import { authInterceptor } from './auth-interceptor';

describe('authInterceptor', () => {
  let http: HttpClient;
  let backend: HttpTestingController;
  let token: string | undefined;

  beforeEach(() => {
    token = 'mon-token';
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
        { provide: AuthService, useValue: { getToken: async () => token } },
      ],
    });
    http = TestBed.inject(HttpClient);
    backend = TestBed.inject(HttpTestingController);
  });

  async function authorizationSentTo(url: string) {
    http.get(url).subscribe();
    await new Promise(resolve => setTimeout(resolve));
    return backend.expectOne(url).request.headers.get('Authorization');
  }

  it('ajoute le token aux requêtes vers la Gateway', async () => {
    expect(await authorizationSentTo(`${environment.gatewayUrl}/EBANK-SERVICE/accounts`)).toBe('Bearer mon-token');
  });

  it("n'envoie pas le token à un autre serveur", async () => {
    expect(await authorizationSentTo('http://autre-site.test/data')).toBeNull();
  });

  it("n'ajoute rien quand l'utilisateur n'est pas connecté", async () => {
    token = undefined;
    expect(await authorizationSentTo(`${environment.gatewayUrl}/EBANK-SERVICE/accounts`)).toBeNull();
  });
});
