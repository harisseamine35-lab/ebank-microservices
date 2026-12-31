import { AsyncPipe } from '@angular/common';
import {
  HttpClient,
  HttpDownloadProgressEvent,
  HttpErrorResponse,
  HttpEvent,
  HttpEventType,
} from '@angular/common/http';
import { Component, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MarkdownComponent } from 'ngx-markdown';
import { catchError, map, Observable, of } from 'rxjs';
import { environment } from '../../environments/environment';
import { toErrorMessage } from '../model/request-status.model';
import { LoadingService } from '../services/loading-service';

// Ce que la page reçoit à chaque événement de la requête
export interface BotEvent {
  type: 'sent' | 'response' | 'other';
  content?: string;
}

@Component({
  selector: 'app-bot',
  imports: [AsyncPipe, FormsModule, MarkdownComponent],
  templateUrl: './bot.html',
})
export class Bot {
  private http = inject(HttpClient);
  protected loadingService = inject(LoadingService);

  // La question saisie dans la zone de texte
  query = '';
  response$!: Observable<BotEvent>;

  // Envoie la question et attend la réponse complète
  askAgent() {
    this.response$ = this.http
      .get(environment.chatUrl, {
        params: { query: this.query },
        // Le chatbot répond avec du texte, pas du JSON
        responseType: 'text',
      })
      .pipe(
        map((content): BotEvent => ({ type: 'response', content })),
        catchError((err: HttpErrorResponse) => this.toErrorEvent(err)),
      );
  }

  // Envoie la question et affiche la réponse au fur et à mesure (streaming)
  askAgentStream() {
    this.response$ = this.http
      .get(environment.chatStreamUrl, {
        params: { query: this.query },
        responseType: 'text',
        // On observe tous les événements, pas seulement la réponse finale
        observe: 'events',
        // Obligatoire pour recevoir les morceaux pendant le téléchargement
        reportProgress: true,
      })
      .pipe(
        map((event) => this.toBotEvent(event)),
        catchError((err: HttpErrorResponse) => this.toErrorEvent(err)),
      );
  }

  // Traduit un événement HTTP en événement simple pour la page
  private toBotEvent(event: HttpEvent<string>): BotEvent {
    switch (event.type) {
      // La requête vient de partir
      case HttpEventType.Sent:
        return { type: 'sent' };
      // Un morceau est arrivé : partialText contient tout le texte reçu jusqu'ici
      case HttpEventType.DownloadProgress:
        return { type: 'response', content: (event as HttpDownloadProgressEvent).partialText };
      // La réponse est complète
      case HttpEventType.Response:
        return { type: 'response', content: event.body ?? '' };
      default:
        return { type: 'other' };
    }
  }

  private toErrorEvent(err: HttpErrorResponse): Observable<BotEvent> {
    return of({ type: 'response', content: toErrorMessage(err) });
  }
}
