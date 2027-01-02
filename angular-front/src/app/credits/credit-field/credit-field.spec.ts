import { ComponentFixture, TestBed } from '@angular/core/testing';
import { CreditField } from './credit-field';

describe('CreditField', () => {
  let fixture: ComponentFixture<CreditField>;
  let number: HTMLInputElement;
  let slider: HTMLInputElement;

  beforeEach(async () => {
    fixture = TestBed.createComponent(CreditField);
    fixture.componentRef.setInput('name', 'amount');
    fixture.componentRef.setInput('label', 'Montant');
    fixture.componentRef.setInput('help', 'De 1000 à 3000');
    fixture.componentRef.setInput('stops', [1000, 2000, 3000]);
    fixture.componentRef.setInput('value', 1000);
    await fixture.whenStable();
    number = fixture.nativeElement.querySelector('#amount');
    slider = fixture.nativeElement.querySelector('[type=range]');
  });

  async function change(input: HTMLInputElement, value: string) {
    input.value = value;
    input.dispatchEvent(new Event('input'));
    await fixture.whenStable();
  }

  it('met à jour le champ quand le curseur bouge', async () => {
    await change(slider, '2');

    expect(number.value).toBe('3000');
  });

  it('garde la valeur exacte saisie et place le curseur juste avant', async () => {
    await change(number, '2500.5');

    expect(fixture.componentInstance.value()).toBe(2500.5);
    expect(slider.value).toBe('1');
  });

  it("remplace l'aide par l'erreur", async () => {
    fixture.componentRef.setInput('error', 'Entrez un montant');
    await fixture.whenStable();

    expect(fixture.nativeElement.textContent).toContain('Entrez un montant');
    expect(fixture.nativeElement.textContent).not.toContain('De 1000 à 3000');
    expect(number.getAttribute('aria-invalid')).toBe('true');
  });
});
