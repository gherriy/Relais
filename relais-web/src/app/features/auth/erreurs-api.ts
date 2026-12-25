import { HttpErrorResponse } from '@angular/common/http';

/** Erreurs d'un appel à l'API, prêtes à afficher : un message général et un message par champ. */
export interface ErreursApi {
  generale: string | null;
  champs: Record<string, string>;
}

/** Corps ProblemDetail renvoyé par l'API (voir GestionnaireErreurs dans relais-api). */
interface ProblemDetail {
  detail?: string;
  erreurs?: Record<string, string>;
}

const SERVEUR_INJOIGNABLE = 'Le serveur ne répond pas. Vérifiez votre connexion et réessayez.';
const ERREUR_INATTENDUE = 'Une erreur est survenue. Réessayez dans un instant.';

export function lireErreursApi(erreur: unknown): ErreursApi {
  if (!(erreur instanceof HttpErrorResponse)) {
    return { generale: ERREUR_INATTENDUE, champs: {} };
  }
  if (erreur.status === 0) {
    return { generale: SERVEUR_INJOIGNABLE, champs: {} };
  }
  const probleme = (erreur.error ?? {}) as ProblemDetail;
  if (probleme.erreurs) {
    return { generale: null, champs: probleme.erreurs };
  }
  if (erreur.status >= 500 || !probleme.detail) {
    return { generale: ERREUR_INATTENDUE, champs: {} };
  }
  return { generale: probleme.detail, champs: {} };
}
