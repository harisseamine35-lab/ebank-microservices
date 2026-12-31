import { Injectable, signal } from '@angular/core';

// Retient si une requête HTTP est en cours
@Injectable({ providedIn: 'root' })
export class LoadingService {
  private loading = signal(false);

  // Version en lecture seule, utilisée dans les pages
  readonly isLoading = this.loading.asReadonly();

  setLoading(value: boolean) {
    this.loading.set(value);
  }
}
