import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { finalize } from 'rxjs';
import { LoadingService } from '../services/loading-service';

// Chaque requête HTTP passe par cette fonction
export const loadingInterceptor: HttpInterceptorFn = (req, next) => {
  const loadingService = inject(LoadingService);
  // Avant l'envoi : le chargement commence
  loadingService.setLoading(true);
  // Quand la requête se termine (succès ou erreur) : le chargement s'arrête
  return next(req).pipe(finalize(() => loadingService.setLoading(false)));
};
