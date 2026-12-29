import { provideHttpClient } from '@angular/common/http';
import {
  HttpTestingController,
  TestRequest,
  provideHttpClientTesting,
} from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';

import { Page } from '../envois/notification.model';
import { CleApi } from './cle-api.model';
import { ClesPage } from './cles-page';

const CLE_COMPLETE = 'rl_live_4fQ9w2KxT7mB1sZpL8vN3cR6';

function cle(modifications: Partial<CleApi> = {}): CleApi {
  return {
    id: 'cle-1',
    nom: 'Site web',
    environnement: 'LIVE',
    prefixe: 'rl_live_4fQ9w2',
    creeLe: '2026-12-01T10:00:00Z',
    derniereUtilisationLe: null,
    revoqueeLe: null,
    ...modifications,
  };
}

function pageDe(contenu: CleApi[]): Page<CleApi> {
  return { contenu, page: 0, taille: 20, totalElements: contenu.length, totalPages: 1 };
}

describe('ClesPage', () => {
  let fixture: ComponentFixture<ClesPage>;
  let http: HttpTestingController;
  let ecran: HTMLElement;

  beforeEach(() => {
    // jsdom ne connaît pas encore les fenêtres <dialog> modales : on simule ouverture et fermeture.
    HTMLDialogElement.prototype.showModal = function (this: HTMLDialogElement) {
      this.open = true;
    };
    HTMLDialogElement.prototype.close = function (this: HTMLDialogElement) {
      this.open = false;
      this.dispatchEvent(new Event('close'));
    };
    TestBed.configureTestingModule({
      imports: [ClesPage],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    });
    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(ClesPage);
    ecran = fixture.nativeElement as HTMLElement;
    // whenStable() attendrait la fin du chargement : tick() lance seulement la requête.
    TestBed.tick();
  });

  afterEach(() => http.verify());

  function demandeDeListe(): TestRequest {
    return http.expectOne((r) => r.url === '/dashboard/cles' && r.method === 'GET');
  }

  async function repondreListe(contenu: CleApi[]): Promise<void> {
    demandeDeListe().flush(pageDe(contenu));
    await fixture.whenStable();
  }

  function bouton(texte: string): HTMLButtonElement {
    return [...ecran.querySelectorAll('button')].find((b) => b.textContent?.trim() === texte)!;
  }

  function saisirLeNom(valeur: string): void {
    const champ = ecran.querySelector<HTMLInputElement>('#cle-nom')!;
    champ.value = valeur;
    champ.dispatchEvent(new Event('input'));
  }

  it('doit afficher le chargement puis les clés avec leur mode et leur dernière utilisation', async () => {
    expect(ecran.querySelector('[aria-busy="true"]')).not.toBeNull();

    await repondreListe([
      cle(),
      cle({ id: 'cle-2', nom: 'Développement', environnement: 'TEST', prefixe: 'rl_test_k9D' }),
    ]);

    const lignes = ecran.querySelectorAll('tbody tr');
    expect(lignes).toHaveLength(2);
    expect(lignes[0].textContent).toContain('Site web');
    expect(lignes[0].textContent).toContain('rl_live_4fQ9w2…');
    expect(lignes[0].textContent).toContain('Production');
    expect(lignes[0].textContent).toContain('Jamais');
    expect(lignes[1].querySelector('.badge-test')?.textContent).toContain('Test');
  });

  it('doit griser une clé révoquée et ne plus proposer de la révoquer', async () => {
    await repondreListe([cle({ revoqueeLe: '2026-11-12T10:00:00Z' })]);

    const ligne = ecran.querySelector('tbody tr')!;
    expect(ligne.classList).toContain('revoquee');
    expect(ligne.textContent).toContain('Révoquée le 12 nov.');
    expect(ligne.querySelector('button')).toBeNull();
  });

  it('doit afficher un état vide quand le compte n’a aucune clé', async () => {
    await repondreListe([]);

    expect(ecran.textContent).toContain("Aucune clé pour l'instant.");
  });

  it('doit afficher l’erreur sous le nom vide sans appeler l’API', async () => {
    await repondreListe([cle()]);
    bouton('Créer une clé').click();
    await fixture.whenStable();

    bouton('Créer la clé').click();
    await fixture.whenStable();

    expect(ecran.querySelector('#cle-nom-erreur')?.textContent).toContain(
      'Le nom de la clé est obligatoire.',
    );
    http.expectNone((r) => r.method === 'POST');
  });

  it('doit créer la clé, l’afficher une seule fois et ne jamais la stocker dans le navigateur', async () => {
    await repondreListe([cle()]);
    bouton('Créer une clé').click();
    await fixture.whenStable();
    saisirLeNom('Appli mobile');
    ecran.querySelector<HTMLInputElement>('input[value="LIVE"]')!.click();

    bouton('Créer la clé').click();
    const creation = http.expectOne((r) => r.method === 'POST');
    expect(creation.request.body).toEqual({ nom: 'Appli mobile', environnement: 'LIVE' });
    creation.flush({
      id: 'cle-2',
      nom: 'Appli mobile',
      environnement: 'LIVE',
      prefixe: 'rl_live_vN3cR6',
      cle: CLE_COMPLETE,
      creeLe: '2026-12-25T10:00:00Z',
    });
    TestBed.tick();
    await repondreListe([cle({ id: 'cle-2', nom: 'Appli mobile' }), cle()]);

    expect(ecran.querySelector('.nouvelle-cle code')?.textContent).toBe(CLE_COMPLETE);
    expect(ecran.querySelector('tbody tr')?.textContent).toContain('Nouvelle');
    expect(JSON.stringify({ ...sessionStorage, ...localStorage })).not.toContain(CLE_COMPLETE);

    bouton("J'ai copié ma clé, masquer").click();
    await fixture.whenStable();
    expect(ecran.textContent).not.toContain(CLE_COMPLETE);
  });

  it('doit copier la nouvelle clé dans le presse-papiers', async () => {
    const ecrire = vi.fn().mockResolvedValue(undefined);
    Object.defineProperty(navigator, 'clipboard', {
      value: { writeText: ecrire },
      configurable: true,
    });
    await repondreListe([]);
    bouton('Créer une clé').click();
    await fixture.whenStable();
    saisirLeNom('Appli mobile');
    bouton('Créer la clé').click();
    http
      .expectOne((r) => r.method === 'POST')
      .flush({
        id: 'cle-2',
        nom: 'Appli mobile',
        environnement: 'TEST',
        prefixe: 'rl_test_vN3cR6',
        cle: CLE_COMPLETE,
        creeLe: '2026-12-25T10:00:00Z',
      });
    TestBed.tick();
    await repondreListe([]);

    bouton('Copier la clé').click();
    await fixture.whenStable();

    expect(ecrire).toHaveBeenCalledWith(CLE_COMPLETE);
    expect(ecran.querySelector('.message-copie')?.textContent).toContain(
      'La clé est dans le presse-papiers.',
    );
  });

  it('doit afficher sous le nom l’erreur renvoyée par l’API', async () => {
    await repondreListe([]);
    bouton('Créer une clé').click();
    await fixture.whenStable();
    saisirLeNom('Appli mobile');

    bouton('Créer la clé').click();
    http
      .expectOne((r) => r.method === 'POST')
      .flush(
        { erreurs: { nom: 'Le nom de la clé ne doit pas dépasser 100 caractères' } },
        { status: 400, statusText: 'Bad Request' },
      );
    await fixture.whenStable();

    expect(ecran.querySelector('#cle-nom-erreur')?.textContent).toContain(
      'Le nom de la clé ne doit pas dépasser 100 caractères',
    );
  });

  it('doit demander une confirmation avant de révoquer, puis recharger la liste', async () => {
    await repondreListe([cle()]);

    ecran.querySelector<HTMLButtonElement>('.bouton-revoquer')!.click();
    await fixture.whenStable();
    const fenetre = ecran.querySelector('dialog')!;
    expect(fenetre.open).toBe(true);
    expect(fenetre.textContent).toContain('Révoquer la clé « Site web » ?');
    http.expectNone((r) => r.method === 'DELETE');

    bouton('Révoquer la clé').click();
    http.expectOne('/dashboard/cles/cle-1').flush(null, { status: 204, statusText: 'No Content' });
    TestBed.tick();
    await repondreListe([cle({ revoqueeLe: '2026-12-25T10:00:00Z' })]);

    expect(fenetre.open).toBe(false);
    expect(ecran.textContent).toContain('La clé « Site web » est révoquée.');
  });

  it('doit masquer le bandeau quand on révoque la clé qu’on vient de créer', async () => {
    await repondreListe([]);
    bouton('Créer une clé').click();
    await fixture.whenStable();
    saisirLeNom('Appli mobile');
    bouton('Créer la clé').click();
    http
      .expectOne((r) => r.method === 'POST')
      .flush({
        id: 'cle-2',
        nom: 'Appli mobile',
        environnement: 'TEST',
        prefixe: 'rl_test_vN3cR6',
        cle: CLE_COMPLETE,
        creeLe: '2026-12-25T10:00:00Z',
      });
    TestBed.tick();
    await repondreListe([cle({ id: 'cle-2', nom: 'Appli mobile' })]);

    ecran.querySelector<HTMLButtonElement>('.bouton-revoquer')!.click();
    await fixture.whenStable();
    bouton('Révoquer la clé').click();
    http.expectOne('/dashboard/cles/cle-2').flush(null, { status: 204, statusText: 'No Content' });
    TestBed.tick();
    await repondreListe([
      cle({ id: 'cle-2', nom: 'Appli mobile', revoqueeLe: '2026-12-25T10:01:00Z' }),
    ]);

    expect(ecran.textContent).not.toContain(CLE_COMPLETE);
    expect(ecran.querySelector('.badge-nouvelle')).toBeNull();
  });

  it('doit fermer la confirmation sans rien révoquer quand on annule', async () => {
    await repondreListe([cle()]);
    ecran.querySelector<HTMLButtonElement>('.bouton-revoquer')!.click();
    await fixture.whenStable();

    bouton('Annuler').click();
    await fixture.whenStable();

    expect(ecran.querySelector('dialog')!.open).toBe(false);
    http.expectNone((r) => r.method === 'DELETE');
  });

  it('doit afficher une erreur avec un bouton Réessayer quand la liste ne charge pas', async () => {
    demandeDeListe().flush(null, { status: 500, statusText: 'Erreur' });
    await fixture.whenStable();

    expect(ecran.querySelector('[role="alert"]')?.textContent).toContain(
      'Impossible de charger vos clés.',
    );
    bouton('Réessayer').click();
    TestBed.tick();
    await repondreListe([]);
  });
});
