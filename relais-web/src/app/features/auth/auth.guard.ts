import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';

import { AuthService } from './auth.service';

/** Protège les pages du tableau de bord : sans session valide, on renvoie vers la connexion. */
export const authGuard: CanActivateFn = () => {
  return inject(AuthService).estConnecte() ? true : inject(Router).createUrlTree(['/connexion']);
};
