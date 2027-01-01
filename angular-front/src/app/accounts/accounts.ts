import { AsyncPipe, DatePipe, DecimalPipe } from '@angular/common';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Component, inject } from '@angular/core';
import { BehaviorSubject, catchError, map, Observable, of, switchMap } from 'rxjs';
import { environment } from '../../environments/environment';
import { Account, AccountListState } from '../model/account.model';
import { RequestStatus, toErrorMessage } from '../model/request-status.model';
import { LoadingService } from '../services/loading-service';
import { OperationForm } from './operation-form';

@Component({
  selector: 'app-accounts',
  imports: [AsyncPipe, DatePipe, DecimalPipe, OperationForm],
  templateUrl: './accounts.html',
})
export class Accounts {
  private http = inject(HttpClient);
  protected loadingService = inject(LoadingService);
  protected readonly RequestStatus = RequestStatus;

  // Chaque valeur envoyée ici recharge la liste (au début, puis après une opération)
  protected reload$ = new BehaviorSubject<void>(undefined);

  // Le $ indique un Observable. Le subscribe est fait dans le HTML avec « | async ».
  accounts$: Observable<AccountListState> = this.reload$.pipe(
    switchMap(() =>
      this.http.get<Account[]>(environment.accountsUrl).pipe(
        // Succès : on range la liste reçue dans un objet « état »
        map((accounts) => ({ accounts, status: RequestStatus.SUCCESS })),
        // Erreur : on renvoie un état qui contient le message à afficher
        catchError((err: HttpErrorResponse) =>
          of({ status: RequestStatus.ERROR, errorMessage: toErrorMessage(err) }),
        ),
      ),
    ),
  );
}
