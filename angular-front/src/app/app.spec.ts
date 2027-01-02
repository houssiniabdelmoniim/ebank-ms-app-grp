import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { App } from './app';
import { AuthService, Role } from './services/auth';

describe('App', () => {
  async function render(connected: boolean, role: Role = 'CLIENT') {
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [
        provideRouter([]),
        {
          provide: AuthService,
          useValue: { isAuthenticated: () => connected, hasRole: (asked: Role) => connected && asked === role, username: () => 'client1' },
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
    expect(text).toContain('Relevés');
    expect(text).toContain('Telegram');
    expect(text).toContain('Se déconnecter');
  });

  it('réserve les pages du conseiller au conseiller', async () => {
    const text = await render(true, 'CONSEILLER');
    expect(text).toContain('Demandes');
    expect(text).toContain('Tableau de bord');
    expect(text).not.toContain('Notifications');
  });
});
