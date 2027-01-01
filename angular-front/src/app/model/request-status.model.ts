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
  // Message écrit par le micro-service, par exemple « Solde insuffisant »
  if (err.status !== 500 && err.error?.message) return err.error.message;
  if (err.status === 403) return 'Accès refusé.';
  if (err.status === 503) return 'Ce service est arrêté ou démarre encore. Réessayer dans un instant.';
  return `Erreur ${err.status} ${err.statusText}`;
}
