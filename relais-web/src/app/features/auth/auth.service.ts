import { HttpClient } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';
import { Observable, map, tap } from 'rxjs';

export interface InscriptionDemande {
  nomProjet: string;
  email: string;
  motDePasse: string;
}

export interface InscriptionReponse {
  compteId: string;
  nomProjet: string;
  email: string;
  cleApi: string;
}

interface ConnexionReponse {
  jeton: string;
  type: string;
  expireDans: number;
}

interface Session {
  jeton: string;
  expireLe: number;
}

/** Clé de la session dans sessionStorage : elle disparaît quand l'onglet est fermé. */
export const CLE_SESSION = 'relais.session';

/** Inscription, connexion et conservation du JWT du tableau de bord. */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly session = signal<Session | null>(lireSession());

  inscrire(demande: InscriptionDemande): Observable<InscriptionReponse> {
    return this.http.post<InscriptionReponse>('/auth/inscription', demande);
  }

  connecter(email: string, motDePasse: string): Observable<void> {
    return this.http.post<ConnexionReponse>('/auth/connexion', { email, motDePasse }).pipe(
      tap((reponse) => this.ouvrirSession(reponse)),
      map(() => undefined),
    );
  }

  deconnecter(): void {
    sessionStorage.removeItem(CLE_SESSION);
    this.session.set(null);
  }

  /** Le JWT à envoyer à l'API, ou null s'il n'y en a pas ou s'il a expiré. */
  jeton(): string | null {
    const session = this.session();
    return session && Date.now() < session.expireLe ? session.jeton : null;
  }

  estConnecte(): boolean {
    return this.jeton() !== null;
  }

  private ouvrirSession(reponse: ConnexionReponse): void {
    const session: Session = {
      jeton: reponse.jeton,
      expireLe: Date.now() + reponse.expireDans * 1000,
    };
    sessionStorage.setItem(CLE_SESSION, JSON.stringify(session));
    this.session.set(session);
  }
}

function lireSession(): Session | null {
  try {
    const valeur = sessionStorage.getItem(CLE_SESSION);
    return valeur ? (JSON.parse(valeur) as Session) : null;
  } catch {
    return null;
  }
}
