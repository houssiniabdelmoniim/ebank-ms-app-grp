import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { App } from './app';
import { AuthService } from './services/auth';

describe('App', () => {
  async function render(connected: boolean) {
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [
        provideRouter([]),
        {
          provide: AuthService,
          useValue: { isAuthenticated: () => connected, hasRole: () => connected, username: () => 'client1' },
        },
      ],
    }).compileComponents();
    const fixture = TestBed.createComponent(App);
    await fixture.whenStable();
    return fixture.nativeElement.textContent;
  }

  it('propose la connexion à un visiteur', async () => {
    expect(await render(false)).toContain('Se connecter');
  });

  it("affiche le nom et les pages d'un client connecté", async () => {
    const text = await render(true);
    expect(text).toContain('client1');
    expect(text).toContain('Notifications');
    expect(text).toContain('Mes relevés');
    expect(text).toContain('Lier mon Telegram');
    expect(text).toContain('Se déconnecter');
  });
});
