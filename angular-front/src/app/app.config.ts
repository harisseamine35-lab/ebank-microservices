import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { ApplicationConfig, provideBrowserGlobalErrorListeners } from '@angular/core';
import { provideRouter } from '@angular/router';
import { provideMarkdown } from 'ngx-markdown';
import { loadingInterceptor } from './interceptors/loading-interceptor';
import { routes } from './app.routes';

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideRouter(routes),
    // Sans cette déclaration, l'intercepteur ne serait jamais appelé
    provideHttpClient(withInterceptors([loadingInterceptor])),
    // Affiche les réponses du chatbot écrites en Markdown (tableaux, listes...)
    provideMarkdown(),
  ],
};
