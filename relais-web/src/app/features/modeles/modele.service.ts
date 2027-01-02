import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { Page } from '../envois/notification.model';
import { DemandeModele, Modele } from './modele.model';

/** Gestion des modèles du compte connecté. Le JWT est ajouté par l'intercepteur. */
@Injectable({ providedIn: 'root' })
export class ModeleService {
  private readonly http = inject(HttpClient);

  /** Les modèles triés par nom. 100 est le maximum accepté par l'API, largement assez pour un compte. */
  lister(): Observable<Page<Modele>> {
    const params = new HttpParams().set('page', 0).set('size', 100);
    return this.http.get<Page<Modele>>('/dashboard/modeles', { params });
  }

  creer(demande: DemandeModele): Observable<Modele> {
    return this.http.post<Modele>('/dashboard/modeles', demande);
  }

  modifier(id: string, demande: DemandeModele): Observable<Modele> {
    return this.http.put<Modele>(`/dashboard/modeles/${encodeURIComponent(id)}`, demande);
  }

  supprimer(id: string): Observable<void> {
    return this.http.delete<void>(`/dashboard/modeles/${encodeURIComponent(id)}`);
  }
}
