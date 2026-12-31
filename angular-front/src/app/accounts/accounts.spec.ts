import { registerLocaleData } from '@angular/common';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import localeFr from '@angular/common/locales/fr';
import { LOCALE_ID } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { environment } from '../../environments/environment';
import { Accounts } from './accounts';

describe('Accounts', () => {
  beforeEach(() => {
    registerLocaleData(localeFr);
    TestBed.configureTestingModule({
      imports: [Accounts],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: LOCALE_ID, useValue: 'fr' },
      ],
    });
  });

  it('affiche le compte avec le nom du client', async () => {
    const fixture = TestBed.createComponent(Accounts);
    fixture.detectChanges();
    TestBed.inject(HttpTestingController)
      .expectOne(environment.accountsUrl)
      .flush([{ id: 'CC-1', balance: 12000, currency: 'MAD', customer: { id: 1, name: 'Hassan Alami' } }]);
    await fixture.whenStable();
    fixture.detectChanges();
    const text = fixture.nativeElement.textContent;
    expect(text).toContain('CC-1');
    expect(text).toContain('Hassan Alami');
  });

  it('affiche un message si le backend est arrêté', async () => {
    const fixture = TestBed.createComponent(Accounts);
    fixture.detectChanges();
    TestBed.inject(HttpTestingController)
      .expectOne(environment.accountsUrl)
      .error(new ProgressEvent('error'));
    await fixture.whenStable();
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('.alert-danger').textContent).toContain('Backend injoignable');
  });
});
