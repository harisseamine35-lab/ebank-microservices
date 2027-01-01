import { Component, input } from '@angular/core';
import { CreditStatus } from '../model/credit.model';

// Étiquette de couleur, utilisée dans l'espace client et l'espace conseiller
@Component({
  selector: 'app-status-badge',
  template: `
    @switch (status()) {
      @case ('ACCEPTEE') { <span class="badge text-bg-success">Acceptée</span> }
      @case ('REFUSEE') { <span class="badge text-bg-danger">Refusée</span> }
      @default { <span class="badge text-bg-warning">En attente</span> }
    }
  `,
})
export class StatusBadge {
  status = input.required<CreditStatus>();
}
