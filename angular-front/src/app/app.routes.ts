import { Routes } from '@angular/router';
import { Accounts } from './accounts/accounts';
import { Bot } from './bot/bot';
import { Customers } from './customers/customers';

export const routes: Routes = [
  { path: '', redirectTo: 'accounts', pathMatch: 'full' },
  { path: 'accounts', component: Accounts },
  { path: 'customers', component: Customers },
  { path: 'bot', component: Bot },
];
