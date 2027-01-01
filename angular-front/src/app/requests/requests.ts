import { DatePipe, DecimalPipe } from '@angular/common';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { environment } from '../../environments/environment';
import { StatusBadge } from '../credits/status-badge';
import { CreditRequest } from '../model/credit.model';
import { toErrorMessage } from '../model/request-status.model';

// Espace conseiller : consulter et traiter les demandes des deux canaux
@Component({
  selector: 'app-requests',
  imports: [DatePipe, DecimalPipe, FormsModule, StatusBadge],
  templateUrl: './requests.html',
})
export class Requests {
  private http = inject(HttpClient);

  protected requests = signal<CreditRequest[]>([]);
  protected onlyPending = signal(false);
  protected visible = computed(() =>
    this.requests().filter((r) => !this.onlyPending() || r.status === 'EN_ATTENTE'),
  );
  // Demande en cours de traitement
  protected selected = signal<CreditRequest | null>(null);
  protected error = signal('');
  reason = '';

  constructor() {
    this.load();
  }

  load() {
    this.http.get<CreditRequest[]>(environment.creditsUrl).subscribe({
      next: (requests) => this.requests.set(requests),
      error: (err: HttpErrorResponse) => this.error.set(toErrorMessage(err)),
    });
  }

  select(request: CreditRequest) {
    this.selected.set(request);
    this.reason = '';
    this.error.set('');
  }

  decide(accepted: boolean) {
    const url = `${environment.creditsUrl}/${this.selected()!.id}/decision`;
    this.http.put(url, { accepted, reason: this.reason }).subscribe({
      next: () => {
        this.selected.set(null);
        this.load();
      },
      error: (err: HttpErrorResponse) => {
        this.error.set(toErrorMessage(err));
        this.load();
      },
    });
  }
}
