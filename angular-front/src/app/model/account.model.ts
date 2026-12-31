import { Customer } from './customer.model';
import { RequestStatus } from './request-status.model';

// Un compte bancaire, tel que renvoyé par ebank-service
export interface Account {
  id?: string;
  balance?: number;
  createdAt?: string;
  type?: string;
  currency?: string;
  customer?: Customer;
}

// État de la page : la liste des comptes, ou un message d'erreur
export interface AccountListState {
  accounts?: Account[];
  status?: RequestStatus;
  errorMessage?: string;
}
