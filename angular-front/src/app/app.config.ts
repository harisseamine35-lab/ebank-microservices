import { registerLocaleData } from '@angular/common';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import localeFr from '@angular/common/locales/fr';
import { ApplicationConfig, LOCALE_ID, provideBrowserGlobalErrorListeners } from '@angular/core';
import { provideRouter } from '@angular/router';
import { provideMarkdown } from 'ngx-markdown';
import { loadingInterceptor } from './interceptors/loading-interceptor';
import { routes } from './app.routes';

// Nombres et dates au format français (12 500,50)
registerLocaleData(localeFr);

export const appConfig: ApplicationConfig = {
  providers: [
    { provide: LOCALE_ID, useValue: 'fr' },
    provideBrowserGlobalErrorListeners(),
    provideRouter(routes),
    // Sans cette déclaration, l'intercepteur ne serait jamais appelé
    provideHttpClient(withInterceptors([loadingInterceptor])),
    // Affiche les réponses du chatbot écrites en Markdown (tableaux, listes...)
    provideMarkdown(),
  ],
};
