import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { from, switchMap } from 'rxjs';
import { AuthService } from '../services/auth-service';

// Ajoute le jeton de l'utilisateur à chaque requête envoyée à la gateway
export const authInterceptor: HttpInterceptorFn = (req, next) =>
  from(inject(AuthService).token()).pipe(
    switchMap((token) =>
      next(token ? req.clone({ setHeaders: { Authorization: `Bearer ${token}` } }) : req),
    ),
  );
