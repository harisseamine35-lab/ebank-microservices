import { DatePipe, DecimalPipe } from '@angular/common';
import { HttpClient, HttpContext, HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { catchError, combineLatest, EMPTY, forkJoin, Subject, startWith, switchMap, timer } from 'rxjs';
import { environment } from '../../environments/environment';
import { SILENT } from '../interceptors/loading-interceptor';
import { OperationsReport } from '../model/analytics.model';
import { CreditStats } from '../model/credit.model';
import { toErrorMessage } from '../model/request-status.model';

// Tableau de bord du conseiller, actualisé tout seul toutes les 2 secondes
@Component({
  selector: 'app-dashboard',
  imports: [DatePipe, DecimalPipe, FormsModule],
  templateUrl: './dashboard.html',
})
export class Dashboard {
  private http = inject(HttpClient);

  // Période choisie (vide = pas de limite)
  from = '';
  to = '';
  private filterChanged = new Subject<void>();

  protected credits = signal<CreditStats | null>(null);
  protected operations = signal<OperationsReport | null>(null);
  protected error = signal('');
  protected updatedAt = signal<Date | null>(null);

  constructor() {
    combineLatest([timer(0, 2000), this.filterChanged.pipe(startWith(undefined))])
      .pipe(
        // switchMap annule la requête précédente si elle n'est pas finie
        switchMap(() =>
          forkJoin({
            credits: this.get<CreditStats>(`${environment.creditsUrl}/stats`),
            operations: this.get<OperationsReport>(environment.analyticsUrl),
          }).pipe(
            catchError((err: HttpErrorResponse) => {
              this.error.set(toErrorMessage(err));
              return EMPTY;
            }),
          ),
        ),
        // Arrête l'actualisation quand on quitte la page
        takeUntilDestroyed(),
      )
      .subscribe(({ credits, operations }) => {
        this.error.set('');
        this.credits.set(credits);
        this.operations.set(operations);
        this.updatedAt.set(new Date());
      });
  }

  filter() {
    this.filterChanged.next();
  }

  reset() {
    this.from = this.to = '';
    this.filter();
  }

  // 95 minutes -> « 1 h 35 min »
  protected delay(minutes: number | null): string {
    if (minutes === null) return '-';
    if (minutes < 1) return 'moins de 1 min';
    const total = Math.round(minutes);
    const days = Math.floor(total / 1440);
    const hours = Math.floor((total % 1440) / 60);
    if (days) return `${days} j ${hours} h`;
    return hours ? `${hours} h ${total % 60} min` : `${total} min`;
  }

  private get<T>(url: string) {
    const params: Record<string, string> = {};
    if (this.from) params['from'] = this.from;
    if (this.to) params['to'] = this.to;
    return this.http.get<T>(url, { params, context: new HttpContext().set(SILENT, true) });
  }
}
