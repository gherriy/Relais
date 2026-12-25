import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';

import { AuthService } from './auth.service';

/**
 * Ajoute le JWT aux appels du tableau de bord (/dashboard/...), et à eux seuls : le jeton ne part jamais vers
 * une autre adresse. Si l'API répond 401 (jeton expiré ou refusé), la session est fermée et l'utilisateur
 * revient à l'écran de connexion.
 */
export const jwtInterceptor: HttpInterceptorFn = (requete, suivant) => {
  const auth = inject(AuthService);
  const router = inject(Router);
  const jeton = auth.jeton();

  if (!jeton || !requete.url.startsWith('/dashboard/')) {
    return suivant(requete);
  }

  return suivant(requete.clone({ setHeaders: { Authorization: `Bearer ${jeton}` } })).pipe(
    catchError((erreur: unknown) => {
      if (erreur instanceof HttpErrorResponse && erreur.status === 401) {
        auth.deconnecter();
        void router.navigateByUrl('/connexion');
      }
      return throwError(() => erreur);
    }),
  );
};
