import { RequestStatus } from './request-status.model';

// Un client, tel que renvoyé par customer-service
export interface Customer {
  id?: number;
  name?: string;
  email?: string;
}

// État de la page : la liste des clients, ou un message d'erreur
export interface CustomerListState {
  customers?: Customer[];
  status?: RequestStatus;
  errorMessage?: string;
}
