import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';

import { AuthService, CLE_SESSION } from './auth.service';

describe('AuthService', () => {
  let http: HttpTestingController;

  beforeEach(() => {
    sessionStorage.clear();
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('doit garder le jeton reçu à la connexion', () => {
    const auth = TestBed.inject(AuthService);

    auth.connecter('lea@exemple.fr', 'mot-de-passe-12').subscribe();
    const requete = http.expectOne('/auth/connexion');
    requete.flush({ jeton: 'jwt-de-test', type: 'Bearer', expireDans: 3600 });

    expect(requete.request.method).toBe('POST');
    expect(requete.request.body).toEqual({
      email: 'lea@exemple.fr',
      motDePasse: 'mot-de-passe-12',
    });
    expect(auth.jeton()).toBe('jwt-de-test');
    expect(sessionStorage.getItem(CLE_SESSION)).toContain('jwt-de-test');
  });

  it('doit retrouver la session après un rechargement de la page', () => {
    enregistrerSession('jwt-garde', Date.now() + 60_000);

    expect(TestBed.inject(AuthService).estConnecte()).toBe(true);
  });

  it('doit considérer un jeton expiré comme absent', () => {
    enregistrerSession('jwt-expire', Date.now() - 1);
    const auth = TestBed.inject(AuthService);

    expect(auth.jeton()).toBeNull();
    expect(auth.estConnecte()).toBe(false);
  });

  it('doit oublier le jeton à la déconnexion', () => {
    enregistrerSession('jwt-garde', Date.now() + 60_000);
    const auth = TestBed.inject(AuthService);

    auth.deconnecter();

    expect(auth.jeton()).toBeNull();
    expect(sessionStorage.getItem(CLE_SESSION)).toBeNull();
  });

  it("doit envoyer l'inscription à l'API", () => {
    const demande = {
      nomProjet: 'Mon Appli',
      email: 'lea@exemple.fr',
      motDePasse: 'mot-de-passe-12',
    };

    TestBed.inject(AuthService).inscrire(demande).subscribe();
    const requete = http.expectOne('/auth/inscription');
    requete.flush({
      compteId: 'id',
      nomProjet: 'Mon Appli',
      email: 'lea@exemple.fr',
      cleApi: 'rl_test_x',
    });

    expect(requete.request.body).toEqual(demande);
  });
});

function enregistrerSession(jeton: string, expireLe: number): void {
  sessionStorage.setItem(CLE_SESSION, JSON.stringify({ jeton, expireLe }));
}
