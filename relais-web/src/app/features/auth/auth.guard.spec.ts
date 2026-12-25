import { TestBed } from '@angular/core/testing';
import {
  ActivatedRouteSnapshot,
  Router,
  RouterStateSnapshot,
  UrlTree,
  provideRouter,
} from '@angular/router';

import { authGuard } from './auth.guard';
import { CLE_SESSION } from './auth.service';

describe('authGuard', () => {
  beforeEach(() => {
    sessionStorage.clear();
    TestBed.configureTestingModule({ providers: [provideRouter([])] });
  });

  function verifier(): boolean | UrlTree {
    return TestBed.runInInjectionContext(
      () => authGuard({} as ActivatedRouteSnapshot, {} as RouterStateSnapshot) as boolean | UrlTree,
    );
  }

  it("doit renvoyer vers la connexion quand l'utilisateur n'est pas connecté", () => {
    const resultat = verifier();

    expect(resultat).toBeInstanceOf(UrlTree);
    expect(TestBed.inject(Router).serializeUrl(resultat as UrlTree)).toBe('/connexion');
  });

  it('doit ouvrir la page quand la session est valide', () => {
    sessionStorage.setItem(
      CLE_SESSION,
      JSON.stringify({ jeton: 'jwt-de-test', expireLe: Date.now() + 60_000 }),
    );

    expect(verifier()).toBe(true);
  });
});
