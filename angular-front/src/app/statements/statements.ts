import { DatePipe, DecimalPipe } from '@angular/common';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { environment } from '../../environments/environment';
import { toErrorMessage } from '../model/request-status.model';
import { Statement } from '../model/statement.model';
import { AuthService } from '../services/auth-service';
import { LoadingService } from '../services/loading-service';

// Relevés mensuels : un client voit les siens, un conseiller peut aussi lancer leur génération
@Component({
  selector: 'app-statements',
  imports: [DatePipe, DecimalPipe, FormsModule],
  templateUrl: './statements.html',
})
export class Statements {
  private http = inject(HttpClient);
  protected auth = inject(AuthService);
  protected loadingService = inject(LoadingService);

  protected statements = signal<Statement[]>([]);
  protected selected = signal<Statement | null>(null);
  protected error = signal('');
  protected message = signal('');
  month = previousMonth();

  constructor() {
    this.load();
  }

  load() {
    this.http.get<Statement[]>(environment.statementsUrl).subscribe({
      next: (statements) => this.statements.set(statements),
      error: (err) => this.fail(err),
    });
  }

  // Lance le job Spring Batch pour le mois choisi
  generate() {
    this.error.set('');
    this.message.set('');
    this.http
      .post<{ statements: number }>(`${environment.statementsUrl}/jobs`, {}, { params: { month: this.month } })
      .subscribe({
        next: (result) => {
          this.message.set(`Job terminé : ${result.statements} relevé(s) enregistré(s) ou mis à jour.`);
          this.selected.set(null);
          this.load();
        },
        error: (err) => this.fail(err),
      });
  }

  // Le PDF est demandé avec le jeton : un simple lien ne suffirait pas
  download(statement: Statement) {
    this.http.get(`${environment.statementsUrl}/${statement.id}/pdf`, { responseType: 'blob' }).subscribe({
      next: (pdf) => {
        const link = document.createElement('a');
        link.href = URL.createObjectURL(pdf);
        link.download = `releve-${statement.accountId}-${statement.month}.pdf`;
        link.click();
        URL.revokeObjectURL(link.href);
      },
      error: (err) => this.fail(err),
    });
  }

  private fail(err: HttpErrorResponse) {
    this.error.set(toErrorMessage(err));
  }
}

// Mois précédent au format 2026-12
function previousMonth(): string {
  const now = new Date();
  const date = new Date(now.getFullYear(), now.getMonth() - 1, 1);
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}`;
}
