import { provideHttpClient } from '@angular/common/http';
import {
  HttpTestingController,
  TestRequest,
  provideHttpClientTesting,
} from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';

import { Page } from '../envois/notification.model';
import { Modele } from './modele.model';
import { ModelesPage } from './modeles-page';

function modele(modifications: Partial<Modele> = {}): Modele {
  return {
    id: 'modele-1',
    nom: 'Réinitialiser le mot de passe',
    code: 'reset-mot-de-passe',
    canal: 'EMAIL',
    objet: 'Réinitialisez votre mot de passe',
    message: 'Bonjour {{prenom}},\nVoici votre lien : {{lien}}',
    variables: ['prenom', 'lien'],
    creeLe: '2026-12-01T10:00:00Z',
    modifieLe: '2026-12-01T10:00:00Z',
    ...modifications,
  };
}

function pageDe(contenu: Modele[]): Page<Modele> {
  return { contenu, page: 0, taille: 100, totalElements: contenu.length, totalPages: 1 };
}

describe('ModelesPage', () => {
  let fixture: ComponentFixture<ModelesPage>;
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
      imports: [ModelesPage],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    });
    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(ModelesPage);
    ecran = fixture.nativeElement as HTMLElement;
    TestBed.tick();
  });

  afterEach(() => http.verify());

  function demandeDeListe(): TestRequest {
    return http.expectOne((r) => r.url === '/dashboard/modeles' && r.method === 'GET');
  }

  async function repondreListe(contenu: Modele[]): Promise<void> {
    // Après un reload(), la requête ne part qu'au prochain cycle : tick() la lance.
    TestBed.tick();
    demandeDeListe().flush(pageDe(contenu));
    await fixture.whenStable();
  }

  function bouton(texte: string): HTMLButtonElement {
    return [...ecran.querySelectorAll('button')].find((b) => b.textContent?.trim() === texte)!;
  }

  async function saisir(selecteur: string, valeur: string): Promise<void> {
    const champ = ecran.querySelector<HTMLInputElement | HTMLTextAreaElement>(selecteur)!;
    champ.value = valeur;
    champ.dispatchEvent(new Event('input'));
    await fixture.whenStable();
  }

  async function ouvrir(nom: string): Promise<void> {
    [...ecran.querySelectorAll<HTMLButtonElement>('.element')]
      .find((b) => b.textContent?.includes(nom))!
      .click();
    await fixture.whenStable();
  }

  it('doit afficher le chargement puis la liste des modèles', async () => {
    expect(ecran.querySelector('[aria-busy="true"]')).not.toBeNull();

    await repondreListe([
      modele(),
      modele({ id: 'modele-2', nom: 'Bienvenue', code: 'bienvenue' }),
    ]);

    const elements = ecran.querySelectorAll('.element');
    expect(elements).toHaveLength(2);
    expect(elements[0].textContent).toContain('Réinitialiser le mot de passe');
    expect(elements[0].textContent).toContain('Email · modifié');
  });

  it('doit proposer de créer un premier modèle quand le compte n’en a aucun', async () => {
    await repondreListe([]);

    expect(ecran.textContent).toContain("Aucun modèle pour l'instant.");
    expect(ecran.textContent).toContain('Créez votre premier modèle.');
  });

  it('doit afficher une erreur et permettre de réessayer', async () => {
    demandeDeListe().flush(null, { status: 500, statusText: 'Erreur' });
    await fixture.whenStable();

    expect(ecran.querySelector('[role="alert"]')?.textContent).toContain(
      'Impossible de charger vos modèles.',
    );
    bouton('Réessayer').click();
    await repondreListe([modele()]);
    expect(ecran.querySelectorAll('.element')).toHaveLength(1);
  });

  it('doit filtrer la liste avec la recherche', async () => {
    await repondreListe([
      modele(),
      modele({ id: 'modele-2', nom: 'Bienvenue', code: 'bienvenue' }),
    ]);

    await saisir('input[type="search"]', 'bienv');

    const elements = ecran.querySelectorAll('.element');
    expect(elements).toHaveLength(1);
    expect(elements[0].textContent).toContain('Bienvenue');
  });

  it('doit ouvrir le modèle avec ses variables, l’aperçu et l’appel curl', async () => {
    await repondreListe([modele()]);

    await ouvrir('Réinitialiser');

    const puces = [...ecran.querySelectorAll('.variables li')].map((li) => li.textContent?.trim());
    expect(puces).toEqual(['prenom', 'lien']);
    const exemples = [...ecran.querySelectorAll('.boite-apercu .variable')].map(
      (m) => m.textContent,
    );
    expect(exemples).toEqual(['Karim', 'https://monappli.exemple/r/8k2']);
    const appel = ecran.querySelector('pre')!.textContent!;
    expect(appel).toContain('"modele": "reset-mot-de-passe"');
    expect(appel).toContain('"prenom": "Karim"');
  });

  it('doit mettre à jour les variables trouvées pendant la saisie', async () => {
    await repondreListe([modele()]);
    await ouvrir('Réinitialiser');

    await saisir('#modele-message', 'Bonjour {{prenom}}, votre code est {{code}}.');

    const puces = [...ecran.querySelectorAll('.variables li')].map((li) => li.textContent?.trim());
    expect(puces).toEqual(['prenom', 'code']);
  });

  it('doit créer un modèle avec un code proposé à partir du nom', async () => {
    await repondreListe([]);
    bouton('Nouveau modèle').click();
    await fixture.whenStable();

    await saisir('#modele-nom', 'Facture disponible');
    await saisir('#modele-objet', 'Votre facture {{numero}}');
    await saisir('#modele-message', 'Bonjour {{prenom}}, votre facture est prête.');
    bouton('Enregistrer').click();

    const creation = http.expectOne((r) => r.method === 'POST');
    expect(creation.request.body).toEqual({
      nom: 'Facture disponible',
      code: 'facture-disponible',
      canal: 'EMAIL',
      objet: 'Votre facture {{numero}}',
      message: 'Bonjour {{prenom}}, votre facture est prête.',
    });
    const cree = modele({ id: 'modele-3', nom: 'Facture disponible', code: 'facture-disponible' });
    creation.flush(cree);
    await repondreListe([cree]);

    expect(ecran.querySelector('#titre-editeur')?.textContent).toContain('Facture disponible');
    expect(ecran.textContent).toContain('Le modèle « Facture disponible » est enregistré.');
  });

  it('doit afficher les erreurs sous les champs sans appeler l’API', async () => {
    await repondreListe([]);
    bouton('Nouveau modèle').click();
    await fixture.whenStable();

    await saisir('#modele-code', 'Mon Code');
    bouton('Enregistrer').click();
    await fixture.whenStable();

    expect(ecran.querySelector('#modele-nom-erreur')?.textContent).toContain(
      'Le nom du modèle est obligatoire.',
    );
    expect(ecran.querySelector('#modele-code-aide')?.textContent).toContain(
      'Minuscules, chiffres et tirets seulement',
    );
    http.expectNone((r) => r.method === 'POST');
  });

  it('doit afficher sous le code le conflit renvoyé par l’API', async () => {
    await repondreListe([modele()]);
    await ouvrir('Réinitialiser');

    bouton('Enregistrer').click();
    http
      .expectOne((r) => r.method === 'PUT' && r.url === '/dashboard/modeles/modele-1')
      .flush(
        { detail: 'Un autre modèle utilise déjà le code « reset-mot-de-passe »' },
        { status: 409, statusText: 'Conflict' },
      );
    await fixture.whenStable();

    expect(ecran.querySelector('#modele-code-aide')?.textContent).toContain(
      'Un autre modèle utilise déjà le code',
    );
  });

  it('doit supprimer le modèle après confirmation', async () => {
    await repondreListe([modele()]);
    await ouvrir('Réinitialiser');

    bouton('Supprimer').click();
    await fixture.whenStable();
    expect(ecran.querySelector('dialog')!.open).toBe(true);
    bouton('Supprimer le modèle').click();
    http.expectOne({ method: 'DELETE', url: '/dashboard/modeles/modele-1' }).flush(null);
    await repondreListe([]);

    expect(ecran.querySelector('dialog')!.open).toBe(false);
    expect(ecran.textContent).toContain(
      'Le modèle « Réinitialiser le mot de passe » est supprimé.',
    );
  });
});
