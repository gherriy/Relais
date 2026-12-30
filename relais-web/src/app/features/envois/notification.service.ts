import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import {
  FiltresEnvois,
  NotificationAcceptee,
  NotificationDetail,
  NotificationResume,
  Page,
  Statistiques,
} from './notification.model';

/** Nombre d'envois par page, comme la taille par défaut de l'API. */
export const TAILLE_PAGE = 20;

/** Accès aux envois du compte connecté. Le JWT est ajouté par l'intercepteur. */
@Injectable({ providedIn: 'root' })
export class NotificationService {
  private readonly http = inject(HttpClient);

  /** Liste paginée, des plus récents aux plus anciens. Seuls les filtres remplis sont envoyés. */
  lister(filtres: FiltresEnvois): Observable<Page<NotificationResume>> {
    let params = new HttpParams().set('page', filtres.page).set('size', TAILLE_PAGE);
    if (filtres.statut) {
      params = params.set('statut', filtres.statut);
    }
    if (filtres.canal) {
      params = params.set('canal', filtres.canal);
    }
    const destinataire = filtres.destinataire.trim();
    if (destinataire) {
      params = params.set('destinataire', destinataire);
    }
    return this.http.get<Page<NotificationResume>>('/dashboard/notifications', { params });
  }

  /** Détail d'un envoi du compte : une réponse 404 si l'envoi n'existe pas ou appartient à un autre compte. */
  detail(id: string): Observable<NotificationDetail> {
    return this.http.get<NotificationDetail>(`/dashboard/notifications/${encodeURIComponent(id)}`);
  }

  /** Relance un envoi en échec : 202 si elle est acceptée, 409 si l'envoi n'est pas (ou plus) en échec. */
  relancer(id: string): Observable<NotificationAcceptee> {
    return this.http.post<NotificationAcceptee>(
      `/dashboard/notifications/${encodeURIComponent(id)}/relance`,
      null,
    );
  }

  /** Chiffres des envois créés depuis l'instant donné. */
  statistiques(depuis: Date): Observable<Statistiques> {
    const params = new HttpParams().set('depuis', depuis.toISOString());
    return this.http.get<Statistiques>('/dashboard/notifications/statistiques', { params });
  }
}
