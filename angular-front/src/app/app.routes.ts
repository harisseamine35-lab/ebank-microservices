import { inject } from '@angular/core';
import { CanActivateFn, Router, Routes } from '@angular/router';
import { Accounts } from './accounts/accounts';
import { Bot } from './bot/bot';
import { Credits } from './credits/credits';
import { Customers } from './customers/customers';
import { Dashboard } from './dashboard/dashboard';
import { Requests } from './requests/requests';
import { AuthService } from './services/auth-service';
import { Statements } from './statements/statements';

// Empêche d'ouvrir une page réservée à l'autre rôle
const only = (role: 'CLIENT' | 'CONSEILLER'): CanActivateFn => () =>
  inject(AuthService).hasRole(role) || inject(Router).createUrlTree(['/accounts']);

export const routes: Routes = [
  { path: '', redirectTo: 'accounts', pathMatch: 'full' },
  { path: 'accounts', component: Accounts },
  { path: 'statements', component: Statements },
  { path: 'bot', component: Bot },
  { path: 'credits', component: Credits, canActivate: [only('CLIENT')] },
  { path: 'customers', component: Customers, canActivate: [only('CONSEILLER')] },
  { path: 'requests', component: Requests, canActivate: [only('CONSEILLER')] },
  { path: 'dashboard', component: Dashboard, canActivate: [only('CONSEILLER')] },
  { path: '**', redirectTo: 'accounts' },
];
