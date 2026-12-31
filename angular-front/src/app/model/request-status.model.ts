import { HttpErrorResponse } from '@angular/common/http';

// Résultat possible d'une requête HTTP
export enum RequestStatus {
  SUCCESS = 'SUCCESS',
  ERROR = 'ERROR',
}

// Transforme une erreur HTTP en message lisible pour l'utilisateur
export function toErrorMessage(err: HttpErrorResponse): string {
  if (err.status === 0) {
    return 'Backend injoignable : vérifier que la gateway est démarrée et que CORS est autorisé.';
  }
  return `Erreur ${err.status} ${err.statusText}`;
}
