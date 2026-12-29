import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { Page } from '../envois/notification.model';
import { CleApi, CleCreee, CreationCle } from './cle-api.model';

/** Gestion des clés d'API du compte connecté. Le JWT est ajouté par l'intercepteur. */
@Injectable({ providedIn: 'root' })
export class CleApiService {
  private readonly http = inject(HttpClient);

  /** Liste paginée, des plus récentes aux plus anciennes, clés révoquées comprises. */
  lister(page: number): Observable<Page<CleApi>> {
    const params = new HttpParams().set('page', page).set('size', 20);
    return this.http.get<Page<CleApi>>('/dashboard/cles', { params });
  }

  creer(demande: CreationCle): Observable<CleCreee> {
    return this.http.post<CleCreee>('/dashboard/cles', demande);
  }

  /** La clé est révoquée tout de suite : les appels qui l'utilisent reçoivent une erreur 401. */
  revoquer(id: string): Observable<void> {
    return this.http.delete<void>(`/dashboard/cles/${encodeURIComponent(id)}`);
  }
}
