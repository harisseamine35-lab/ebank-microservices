import { AsyncPipe } from '@angular/common';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Component, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MarkdownComponent } from 'ngx-markdown';
import { catchError, Observable, of } from 'rxjs';
import { environment } from '../../environments/environment';
import { toErrorMessage } from '../model/request-status.model';
import { LoadingService } from '../services/loading-service';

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
  response$!: Observable<string>;

  // Envoie la question et attend la réponse complète
  askAgent() {
    this.response$ = this.http
      .get(environment.chatUrl, {
        params: { query: this.query },
        // Le chatbot répond avec du texte, pas du JSON
        responseType: 'text',
      })
      .pipe(catchError((err: HttpErrorResponse) => of(toErrorMessage(err))));
  }
}
