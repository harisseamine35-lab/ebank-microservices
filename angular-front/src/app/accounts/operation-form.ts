import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Component, inject, input, output, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { environment } from '../../environments/environment';
import { Account } from '../model/account.model';
import { toErrorMessage } from '../model/request-status.model';
import { AuthService } from '../services/auth-service';

// Dépôt ou retrait pour le conseiller, virement pour le client
@Component({
  selector: 'app-operation-form',
  imports: [FormsModule],
  templateUrl: './operation-form.html',
})
export class OperationForm {
  private http = inject(HttpClient);
  protected auth = inject(AuthService);

  accounts = input.required<Account[]>();
  // Prévient la page parente qu'il faut recharger les soldes
  done = output<void>();
  protected message = signal('');
  protected error = signal('');

  type: 'credit' | 'debit' = 'credit';
  from = '';
  to = '';
  amount: number | null = null;

  submit() {
    const url = environment.accountsUrl;
    const request = this.auth.hasRole('CONSEILLER')
      ? this.http.post(`${url}/${this.from}/${this.type}`, { amount: this.amount })
      : this.http.post(`${url}/transfer`, { from: this.from, to: this.to.trim().toUpperCase(), amount: this.amount });
    this.message.set('');
    this.error.set('');
    request.subscribe({
      next: () => {
        this.message.set('Opération enregistrée.');
        this.amount = null;
        this.done.emit();
      },
      error: (err: HttpErrorResponse) => this.error.set(toErrorMessage(err)),
    });
  }
}
