import { DatePipe, DecimalPipe } from '@angular/common';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { environment } from '../../environments/environment';
import { CreditRequest } from '../model/credit.model';
import { toErrorMessage } from '../model/request-status.model';
import { LoadingService } from '../services/loading-service';
import { StatusBadge } from './status-badge';

// Espace client : déposer une demande, suivre ses demandes, associer Telegram
@Component({
  selector: 'app-credits',
  imports: [DatePipe, DecimalPipe, FormsModule, StatusBadge],
  templateUrl: './credits.html',
})
export class Credits {
  private http = inject(HttpClient);
  protected loadingService = inject(LoadingService);

  amount: number | null = null;
  durationMonths: number | null = null;
  // true : le récapitulatif est affiché et attend la confirmation
  protected confirming = signal(false);
  protected reference = signal('');
  protected error = signal('');
  protected requests = signal<CreditRequest[]>([]);
  // null tant que la réponse du serveur n'est pas arrivée
  protected linked = signal<boolean | null>(null);
  protected code = signal<{ code: string; expiresAt: string } | null>(null);

  constructor() {
    this.load();
  }

  load() {
    this.http.get<CreditRequest[]>(`${environment.creditsUrl}/mine`).subscribe({
      next: (requests) => this.requests.set(requests),
      error: (err) => this.fail(err),
    });
    this.http.get<{ linked: boolean }>(`${environment.creditsUrl}/telegram`).subscribe({
      next: (status) => {
        this.linked.set(status.linked);
        if (status.linked) this.code.set(null);
      },
      error: (err) => this.fail(err),
    });
  }

  // Première étape : afficher le récapitulatif, rien n'est envoyé
  review() {
    this.reference.set('');
    this.error.set('');
    this.confirming.set(true);
  }

  // Seconde étape : envoyer la demande
  submit() {
    const body = { amount: this.amount, durationMonths: this.durationMonths };
    this.http.post<CreditRequest>(environment.creditsUrl, body).subscribe({
      next: (request) => {
        this.reference.set(request.reference);
        this.confirming.set(false);
        this.amount = this.durationMonths = null;
        this.load();
      },
      error: (err) => {
        this.confirming.set(false);
        this.fail(err);
      },
    });
  }

  createCode() {
    this.http
      .post<{ code: string; expiresAt: string }>(`${environment.creditsUrl}/telegram/code`, {})
      .subscribe({ next: (code) => this.code.set(code), error: (err) => this.fail(err) });
  }

  unlink() {
    this.http.delete(`${environment.creditsUrl}/telegram`).subscribe({
      next: () => this.load(),
      error: (err) => this.fail(err),
    });
  }

  private fail(err: HttpErrorResponse) {
    this.error.set(toErrorMessage(err));
  }
}
