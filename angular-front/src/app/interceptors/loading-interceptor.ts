import { HttpContextToken, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { finalize } from 'rxjs';
import { LoadingService } from '../services/loading-service';

// À mettre à true pour les requêtes automatiques : elles n'affichent pas l'indicateur de chargement
export const SILENT = new HttpContextToken(() => false);

// Chaque requête HTTP passe par cette fonction
export const loadingInterceptor: HttpInterceptorFn = (req, next) => {
  if (req.context.get(SILENT)) return next(req);
  const loadingService = inject(LoadingService);
  // Avant l'envoi : le chargement commence
  loadingService.setLoading(true);
  // Quand la requête se termine (succès ou erreur) : le chargement s'arrête
  return next(req).pipe(finalize(() => loadingService.setLoading(false)));
};
