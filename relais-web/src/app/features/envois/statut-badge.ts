import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';

import { StatutNotification } from './notification.model';

const LIBELLES: Record<StatutNotification, string> = {
  ENVOYEE: 'Envoyé',
  EN_ATTENTE: 'En attente',
  ECHEC: 'Échec',
};

/** Statut d'un envoi : toujours un texte en plus de la couleur, pour ne pas dépendre de la seule couleur. */
@Component({
  selector: 'app-statut-badge',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `<span class="badge" [class]="classe()"
    ><span class="pastille" aria-hidden="true"></span>{{ libelle() }}</span
  >`,
  styles: `
    .badge {
      display: inline-flex;
      align-items: center;
      gap: 6px;
      padding: 3px 9px;
      border-radius: 99px;
      font-size: 12px;
      font-weight: 500;
      white-space: nowrap;
    }

    .pastille {
      width: 6px;
      height: 6px;
      border-radius: 50%;
      background: currentColor;
    }

    .envoyee {
      background: #eaf6ef;
      color: #146c3c;
    }

    .en_attente {
      background: #f1f1ef;
      color: #3f3f3d;
    }

    .echec {
      background: #fcebea;
      color: #a2251c;
    }
  `,
})
export class StatutBadge {
  readonly statut = input.required<StatutNotification>();

  protected readonly libelle = computed(() => LIBELLES[this.statut()]);
  protected readonly classe = computed(() => this.statut().toLowerCase());
}
