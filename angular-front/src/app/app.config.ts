import { registerLocaleData } from '@angular/common';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import localeFr from '@angular/common/locales/fr';
import {
  ApplicationConfig,
  inject,
  LOCALE_ID,
  provideAppInitializer,
  provideBrowserGlobalErrorListeners,
} from '@angular/core';
import { provideRouter } from '@angular/router';
import { provideMarkdown } from 'ngx-markdown';
import { authInterceptor } from './interceptors/auth-interceptor';
import { loadingInterceptor } from './interceptors/loading-interceptor';
import { routes } from './app.routes';
import { AuthService } from './services/auth-service';

// Nombres et dates au format français (12 500,50)
registerLocaleData(localeFr);

export const appConfig: ApplicationConfig = {
  providers: [
    { provide: LOCALE_ID, useValue: 'fr' },
    provideBrowserGlobalErrorListeners(),
    // La connexion est faite avant d'afficher la première page
    provideAppInitializer(() => inject(AuthService).init()),
    provideRouter(routes),
    // Sans cette déclaration, les intercepteurs ne seraient jamais appelés
    provideHttpClient(withInterceptors([loadingInterceptor, authInterceptor])),
    // Affiche les réponses du chatbot écrites en Markdown (tableaux, listes...)
    provideMarkdown(),
  ],
};
