import { AsyncPipe, DatePipe, DecimalPipe } from '@angular/common';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Component, inject } from '@angular/core';
import { catchError, map, Observable, of } from 'rxjs';
import { environment } from '../../environments/environment';
import { Account, AccountListState } from '../model/account.model';
import { RequestStatus, toErrorMessage } from '../model/request-status.model';
import { LoadingService } from '../services/loading-service';

@Component({
  selector: 'app-accounts',
  imports: [AsyncPipe, DatePipe, DecimalPipe],
  templateUrl: './accounts.html',
})
export class Accounts {
  private http = inject(HttpClient);
  protected loadingService = inject(LoadingService);
  protected readonly RequestStatus = RequestStatus;

  // Le $ indique un Observable. Le subscribe est fait dans le HTML avec « | async ».
  accounts$: Observable<AccountListState> = this.http.get<Account[]>(environment.accountsUrl).pipe(
    // Succès : on range la liste reçue dans un objet « état »
    map((accounts) => ({ accounts, status: RequestStatus.SUCCESS })),
    // Erreur : on renvoie un état qui contient le message à afficher
    catchError((err: HttpErrorResponse) =>
      of({ status: RequestStatus.ERROR, errorMessage: toErrorMessage(err) }),
    ),
  );
}
