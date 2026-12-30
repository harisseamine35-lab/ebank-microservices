import { AsyncPipe } from '@angular/common';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Component, inject } from '@angular/core';
import { catchError, map, Observable, of } from 'rxjs';
import { environment } from '../../environments/environment';
import { Customer, CustomerListState } from '../model/customer.model';
import { RequestStatus, toErrorMessage } from '../model/request-status.model';
import { LoadingService } from '../services/loading-service';

@Component({
  selector: 'app-customers',
  imports: [AsyncPipe],
  templateUrl: './customers.html',
})
export class Customers {
  private http = inject(HttpClient);
  protected loadingService = inject(LoadingService);
  protected readonly RequestStatus = RequestStatus;

  // Le $ indique un Observable. Le subscribe est fait dans le HTML avec « | async ».
  customers$: Observable<CustomerListState> = this.http.get<Customer[]>(environment.customersUrl).pipe(
    // Succès : on range la liste reçue dans un objet « état »
    map((customers) => ({ customers, status: RequestStatus.SUCCESS })),
    // Erreur : on renvoie un état qui contient le message à afficher
    catchError((err: HttpErrorResponse) =>
      of({ status: RequestStatus.ERROR, errorMessage: toErrorMessage(err) }),
    ),
  );
}
