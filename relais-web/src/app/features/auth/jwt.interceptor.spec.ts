import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';

import { AuthService, CLE_SESSION } from './auth.service';
import { jwtInterceptor } from './jwt.interceptor';

describe('jwtInterceptor', () => {
  let http: HttpTestingController;
  let client: HttpClient;

  function configurer(): void {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([jwtInterceptor])),
        provideHttpClientTesting(),
        provideRouter([]),
      ],
    });
    http = TestBed.inject(HttpTestingController);
    client = TestBed.inject(HttpClient);
  }

  beforeEach(() => sessionStorage.clear());

  afterEach(() => http.verify());

  it('doit ajouter le JWT aux appels du tableau de bord', () => {
    ouvrirSession();
    configurer();

    client.get('/dashboard/cles').subscribe();
    const requete = http.expectOne('/dashboard/cles');
    requete.flush({});

    expect(requete.request.headers.get('Authorization')).toBe('Bearer jwt-de-test');
  });

  it('ne doit pas envoyer le JWT en dehors du tableau de bord', () => {
    ouvrirSession();
    configurer();

    client.post('/auth/connexion', {}).subscribe();
    const requete = http.expectOne('/auth/connexion');
    requete.flush({});

    expect(requete.request.headers.has('Authorization')).toBe(false);
  });

  it("ne doit rien ajouter quand l'utilisateur n'est pas connecté", () => {
    configurer();

    client.get('/dashboard/cles').subscribe();
    const requete = http.expectOne('/dashboard/cles');
    requete.flush({});

    expect(requete.request.headers.has('Authorization')).toBe(false);
  });

  it('doit fermer la session et revenir à la connexion quand le jeton est refusé', () => {
    ouvrirSession();
    configurer();
    const navigation = vi.spyOn(TestBed.inject(Router), 'navigateByUrl').mockResolvedValue(true);

    client.get('/dashboard/cles').subscribe({ error: () => undefined });
    http.expectOne('/dashboard/cles').flush(null, { status: 401, statusText: 'Unauthorized' });

    expect(TestBed.inject(AuthService).estConnecte()).toBe(false);
    expect(navigation).toHaveBeenCalledWith('/connexion');
  });
});

function ouvrirSession(): void {
  sessionStorage.setItem(
    CLE_SESSION,
    JSON.stringify({ jeton: 'jwt-de-test', expireLe: Date.now() + 60_000 }),
  );
}
