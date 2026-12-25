import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';

import { AuthService } from '../auth.service';
import { Inscription } from './inscription';

describe('Inscription', () => {
  let fixture: ComponentFixture<Inscription>;
  let http: HttpTestingController;
  let page: HTMLElement;

  beforeEach(async () => {
    sessionStorage.clear();
    TestBed.configureTestingModule({
      imports: [Inscription],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    });
    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(Inscription);
    page = fixture.nativeElement as HTMLElement;
    await fixture.whenStable();
  });

  afterEach(() => http.verify());

  function saisir(id: string, valeur: string): void {
    const champ = page.querySelector<HTMLInputElement>(`#${id}`)!;
    champ.value = valeur;
    champ.dispatchEvent(new Event('input'));
  }

  function remplir(motDePasse = 'mot-de-passe-12'): void {
    saisir('inscription-nom-projet', 'Mon Appli');
    saisir('inscription-email', 'lea@exemple.fr');
    saisir('inscription-mot-de-passe', motDePasse);
  }

  async function valider(): Promise<void> {
    page.querySelector<HTMLButtonElement>('button[type="submit"]')!.click();
    await fixture.whenStable();
  }

  function bouton(texte: string): HTMLButtonElement | undefined {
    return Array.from(page.querySelectorAll('button')).find((b) => b.textContent?.includes(texte));
  }

  it('doit refuser un mot de passe de moins de 12 caractères, sous le champ', async () => {
    remplir('trop-court');

    await valider();

    expect(page.querySelector('#inscription-mot-de-passe-aide')?.textContent).toContain(
      'au moins 12 caractères',
    );
    http.expectNone('/auth/inscription');
  });

  it('doit afficher la clé de test une seule fois avec un bouton Copier', async () => {
    remplir();
    await valider();

    const inscription = http.expectOne('/auth/inscription');
    expect(inscription.request.body).toEqual({
      nomProjet: 'Mon Appli',
      email: 'lea@exemple.fr',
      motDePasse: 'mot-de-passe-12',
    });
    inscription.flush({
      compteId: '0d23c42a',
      nomProjet: 'Mon Appli',
      email: 'lea@exemple.fr',
      cleApi: 'rl_test_9Hc2LmQ4xW8tPz1R',
    });
    http
      .expectOne('/auth/connexion')
      .flush({ jeton: 'jwt-de-test', type: 'Bearer', expireDans: 3600 });
    await fixture.whenStable();

    expect(page.querySelector('code')?.textContent).toBe('rl_test_9Hc2LmQ4xW8tPz1R');
    expect(bouton('Copier')).toBeDefined();
    expect(page.querySelector('form')).toBeNull();
    expect(TestBed.inject(AuthService).estConnecte()).toBe(true);
    // La clé complète n'est jamais enregistrée dans le navigateur.
    expect(JSON.stringify(sessionStorage)).not.toContain('rl_test_9Hc2LmQ4xW8tPz1R');
  });

  it('doit copier la clé dans le presse-papiers', async () => {
    const ecrire = vi.fn().mockResolvedValue(undefined);
    Object.defineProperty(navigator, 'clipboard', {
      value: { writeText: ecrire },
      configurable: true,
    });
    remplir();
    await valider();
    http.expectOne('/auth/inscription').flush({ cleApi: 'rl_test_abc' });
    http.expectOne('/auth/connexion').flush({ jeton: 'jwt', type: 'Bearer', expireDans: 3600 });
    await fixture.whenStable();

    bouton('Copier')!.click();
    await fixture.whenStable();

    expect(ecrire).toHaveBeenCalledWith('rl_test_abc');
    expect(bouton('Copiée')).toBeDefined();
  });

  it('doit afficher sous le champ email que le compte existe déjà', async () => {
    remplir();
    await valider();

    http
      .expectOne('/auth/inscription')
      .flush(
        { status: 409, detail: 'Un compte existe déjà avec cet email' },
        { status: 409, statusText: 'Conflict' },
      );
    await fixture.whenStable();

    expect(page.querySelector('#inscription-email-erreur')?.textContent).toContain(
      'Un compte existe déjà avec cet email',
    );
    expect(page.querySelector('code')).toBeNull();
  });

  it('doit afficher sous chaque champ les erreurs de validation renvoyées par l’API', async () => {
    remplir();
    await valider();

    http.expectOne('/auth/inscription').flush(
      {
        status: 400,
        detail: 'Un ou plusieurs champs sont invalides',
        erreurs: { nomProjet: 'Le nom du projet est obligatoire' },
      },
      { status: 400, statusText: 'Bad Request' },
    );
    await fixture.whenStable();

    expect(page.querySelector('#inscription-nom-projet-erreur')?.textContent).toContain(
      'Le nom du projet est obligatoire',
    );
  });
});
