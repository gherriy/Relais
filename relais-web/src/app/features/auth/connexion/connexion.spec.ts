import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';

import { AuthService } from '../auth.service';
import { Connexion } from './connexion';

describe('Connexion', () => {
  let fixture: ComponentFixture<Connexion>;
  let http: HttpTestingController;
  let page: HTMLElement;

  beforeEach(async () => {
    sessionStorage.clear();
    TestBed.configureTestingModule({
      imports: [Connexion],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    });
    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(Connexion);
    page = fixture.nativeElement as HTMLElement;
    await fixture.whenStable();
  });

  afterEach(() => http.verify());

  function saisir(id: string, valeur: string): void {
    const champ = page.querySelector<HTMLInputElement>(`#${id}`)!;
    champ.value = valeur;
    champ.dispatchEvent(new Event('input'));
  }

  async function valider(): Promise<void> {
    page.querySelector<HTMLButtonElement>('button[type="submit"]')!.click();
    await fixture.whenStable();
  }

  it('doit afficher une erreur sous chaque champ vide sans appeler l’API', async () => {
    await valider();

    expect(page.querySelector('#connexion-email-erreur')?.textContent).toContain(
      "L'email est obligatoire.",
    );
    expect(page.querySelector('#connexion-mot-de-passe-erreur')?.textContent).toContain(
      'Le mot de passe est obligatoire.',
    );
    http.expectNone('/auth/connexion');
  });

  it('doit signaler un email mal écrit sous le champ email', async () => {
    saisir('connexion-email', 'lea-exemple.fr');
    saisir('connexion-mot-de-passe', 'mot-de-passe-12');

    await valider();

    expect(page.querySelector('#connexion-email-erreur')?.textContent).toContain(
      "L'email n'est pas valide.",
    );
    http.expectNone('/auth/connexion');
  });

  it('doit afficher le message neutre de l’API quand les identifiants sont refusés', async () => {
    saisir('connexion-email', 'lea@exemple.fr');
    saisir('connexion-mot-de-passe', 'mauvais-mot-de-passe');
    await valider();

    http
      .expectOne('/auth/connexion')
      .flush(
        { status: 401, detail: 'Email ou mot de passe incorrect' },
        { status: 401, statusText: 'Unauthorized' },
      );
    await fixture.whenStable();

    expect(page.querySelector('[role="alert"]')?.textContent).toContain(
      'Email ou mot de passe incorrect',
    );
    expect(TestBed.inject(AuthService).estConnecte()).toBe(false);
  });

  it('doit ouvrir les envois après une connexion réussie', async () => {
    const navigation = vi.spyOn(TestBed.inject(Router), 'navigateByUrl').mockResolvedValue(true);
    saisir('connexion-email', 'lea@exemple.fr');
    saisir('connexion-mot-de-passe', 'mot-de-passe-12');
    await valider();

    http
      .expectOne('/auth/connexion')
      .flush({ jeton: 'jwt-de-test', type: 'Bearer', expireDans: 3600 });

    expect(TestBed.inject(AuthService).jeton()).toBe('jwt-de-test');
    expect(navigation).toHaveBeenCalledWith('/envois');
  });
});
