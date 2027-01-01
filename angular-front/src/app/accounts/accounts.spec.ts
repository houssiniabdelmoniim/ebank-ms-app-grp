import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter, Router } from '@angular/router';
import { vi } from 'vitest';
import { environment } from '../../environments/environment';
import { Accounts } from './accounts';

describe('Accounts', () => {
  let fixture: ComponentFixture<Accounts>;
  let backend: HttpTestingController;

  const accounts = [
    { id: 'aaaaaaaa-1', balance: 1500.5, type: 'CURRENT-ACCOUNT', createdAt: '2027-01-01T10:00:00Z', customerId: 1 },
    { id: 'bbbbbbbb-2', balance: 800, type: 'SAVING-ACCOUNT', createdAt: '2027-01-01T10:00:00Z', customerId: 1 },
    { id: 'cccccccc-3', balance: 42, type: 'CURRENT-ACCOUNT', createdAt: '2027-01-01T10:00:00Z', customerId: 2 },
  ];

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [Accounts],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    });
    fixture = TestBed.createComponent(Accounts);
    backend = TestBed.inject(HttpTestingController);
    TestBed.tick();
  });

  const request = () => backend.expectOne(`${environment.gatewayUrl}/EBANK-SERVICE/accounts`);
  const text = () => fixture.nativeElement.textContent.replace(/\s+/g, ' ');

  async function click(label: string) {
    const buttons: HTMLButtonElement[] = [...fixture.nativeElement.querySelectorAll('button')];
    buttons.find((button) => button.textContent?.includes(label))!.click();
    await fixture.whenStable();
  }

  it('affiche les comptes et le total du premier client', async () => {
    request().flush(accounts);
    await fixture.whenStable();

    expect(text()).toContain('Compte courant du client 1');
    expect(text()).toContain('2 300,50 sur 2 comptes');
  });

  it('ouvre la page sur un compte courant', async () => {
    request().flush([accounts[1], accounts[0]]);
    await fixture.whenStable();

    expect(text()).toContain('Compte courant du client 1');
  });

  it('change de compte avec le filtre par client', async () => {
    request().flush(accounts);
    await fixture.whenStable();
    await click('Client 2');

    expect(text()).toContain('Compte courant du client 2');
    expect(text()).toContain('42,00 sur 1 compte');
  });

  it("transmet la question sur le compte choisi à l'assistant", async () => {
    const navigate = vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);
    request().flush(accounts);
    await fixture.whenStable();
    await click('Interroger');

    expect(navigate).toHaveBeenCalledWith(['/ebank-bot'], {
      queryParams: { question: 'Quel est le solde du compte aaaaaaaa-1 ?' },
    });
  });

  it('affiche un message quand le service ne répond pas', async () => {
    request().flush(null, { status: 503, statusText: 'Service Unavailable' });
    await fixture.whenStable();

    expect(text()).toContain('Impossible de charger les comptes');
  });
});
