import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, computed, inject, input, signal } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';

import { MiseEnPageTableau } from '../../../shared/mise-en-page/mise-en-page-tableau';
import { lireErreursApi } from '../../auth/erreurs-api';
import { Canal, NotificationDetail } from '../notification.model';
import { NotificationService } from '../notification.service';
import { StatutBadge } from '../statut-badge';

const LIBELLES_CANAL: Record<Canal, string> = { EMAIL: 'Email' };

const DATE_ET_HEURE = new Intl.DateTimeFormat('fr-FR', {
  dateStyle: 'medium',
  timeStyle: 'medium',
});

/** La requête telle que l'application l'a envoyée à POST /v1/notifications. */
function requeteRecue(envoi: NotificationDetail): string {
  const corps = {
    canal: envoi.canal,
    destinataire: envoi.destinataire,
    sujet: envoi.sujet,
    contenu: envoi.contenu,
  };
  return JSON.stringify(corps, null, 2);
}

/** Écran Détail d'un envoi : informations, historique des tentatives et requête reçue. */
@Component({
  selector: 'app-detail-envoi',
  imports: [MiseEnPageTableau, RouterLink, StatutBadge],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './detail-envoi.html',
  styleUrl: './detail-envoi.scss',
})
export class DetailEnvoi {
  private readonly notifications = inject(NotificationService);

  /** Le paramètre :id de l'URL, passé par le routeur (withComponentInputBinding). */
  readonly id = input.required<string>();

  protected readonly libellesCanal = LIBELLES_CANAL;
  protected readonly copie = signal<'copiee' | 'impossible' | null>(null);
  protected readonly relanceEnCours = signal(false);
  protected readonly relanceAcceptee = signal(false);
  protected readonly erreurRelance = signal<string | null>(null);

  protected readonly envoi = rxResource({
    params: () => this.id(),
    stream: ({ params }) => this.notifications.detail(params),
  });

  /** 404 : l'envoi n'existe pas ou appartient à un autre compte. On ne distingue pas les deux cas. */
  protected readonly introuvable = computed(() => {
    const erreur = this.envoi.error();
    return erreur instanceof HttpErrorResponse && erreur.status === 404;
  });

  protected readonly requete = computed(() =>
    this.envoi.hasValue() ? requeteRecue(this.envoi.value()) : '',
  );

  /**
   * Relance l'envoi. En cas de succès, on affiche tout de suite le statut renvoyé par l'API (EN_ATTENTE) sans
   * recharger l'écran. En cas de 409, l'envoi a changé entre-temps : on le recharge pour montrer son vrai statut.
   */
  protected relancer(): void {
    this.relanceEnCours.set(true);
    this.relanceAcceptee.set(false);
    this.erreurRelance.set(null);
    this.notifications.relancer(this.id()).subscribe({
      next: (reponse) => {
        this.relanceEnCours.set(false);
        this.relanceAcceptee.set(true);
        this.envoi.update((detail) => detail && { ...detail, statut: reponse.statut });
      },
      error: (erreur: unknown) => {
        this.relanceEnCours.set(false);
        this.erreurRelance.set(lireErreursApi(erreur).generale);
        if (erreur instanceof HttpErrorResponse && erreur.status === 409) {
          this.envoi.reload();
        }
      },
    });
  }

  protected async copierLaRequete(): Promise<void> {
    try {
      await navigator.clipboard.writeText(this.requete());
      this.copie.set('copiee');
    } catch {
      this.copie.set('impossible');
    }
  }

  protected formaterDate(iso: string): string {
    return DATE_ET_HEURE.format(new Date(iso));
  }
}
