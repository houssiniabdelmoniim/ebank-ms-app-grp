import { ComponentFixture, TestBed } from '@angular/core/testing';
import { CreditSchedule } from './credit-schedule';

describe('CreditSchedule', () => {
  let fixture: ComponentFixture<CreditSchedule>;
  let page: HTMLElement;

  beforeEach(async () => {
    fixture = TestBed.createComponent(CreditSchedule);
    fixture.componentRef.setInput('amount', 50000);
    fixture.componentRef.setInput('months', 36);
    await fixture.whenStable();
    page = fixture.nativeElement;
  });

  it('montre une barre par année et le montant de celle choisie', async () => {
    const bars = page.querySelectorAll('button');
    expect(bars.length).toBe(3);
    expect(page.querySelector('strong')?.textContent).toMatch(/^50\s000,00/);

    bars[2].click();
    await fixture.whenStable();

    expect(page.querySelector('p')?.textContent).toContain('année 3');
  });

  it('revient à la dernière année quand la durée diminue', async () => {
    page.querySelectorAll('button')[2].click();
    fixture.componentRef.setInput('months', 24);
    await fixture.whenStable();

    expect(page.querySelector('p')?.textContent).toContain('année 2');
  });
});
