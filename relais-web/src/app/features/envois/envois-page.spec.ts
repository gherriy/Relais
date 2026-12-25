import { provideHttpClient } from '@angular/common/http';
import {
  HttpTestingController,
  TestRequest,
  provideHttpClientTesting,
} from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';

import { DELAI_RECHERCHE_MS, EnvoisPage } from './envois-page';
import { NotificationResume, Page } from './notification.model';

const URL_LISTE = '/dashboard/notifications';
const URL_CHIFFRES = '/dashboard/notifications/statistiques';

function envoi(
  id: string,
  statut: NotificationResume['statut'],
  destinataire: string,
): NotificationResume {
  const maintenant = new Date().toISOString();
  return {
    id,
    canal: 'EMAIL',
    destinataire,
    sujet: 'Bienvenue',
    statut,
    creeLe: maintenant,
    misAJourLe: maintenant,
  };
}

function pageDe(
  contenu: NotificationResume[],
  page = 0,
  totalElements = contenu.length,
): Page<NotificationResume> {
  return { contenu, page, taille: 20, totalElements, totalPages: Math.ceil(totalElements / 20) };
}

describe('EnvoisPage', () => {
  let fixture: ComponentFixture<EnvoisPage>;
  let http: HttpTestingController;
  let ecran: HTMLElement;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [EnvoisPage],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    });
    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(EnvoisPage);
    ecran = fixture.nativeElement as HTMLElement;
    // whenStable() attendrait la fin des chargements : tick() lance seulement les requêtes.
    TestBed.tick();
  });

  afterEach(() => http.verify());

  function demandeDeListe(): TestRequest {
    return http.expectOne((r) => r.url === URL_LISTE);
  }

  async function repondreChiffresEtListe(liste: Page<NotificationResume>): Promise<TestRequest> {
    http
      .expectOne((r) => r.url === URL_CHIFFRES)
      .flush({ envoyees: 1284, enAttente: 3, enEchec: 12 });
    const requete = demandeDeListe();
    requete.flush(liste);
    await fixture.whenStable();
    return requete;
  }

  function bouton(texte: string): HTMLButtonElement {
    return [...ecran.querySelectorAll('button')].find((b) => b.textContent?.trim() === texte)!;
  }

  it('doit afficher l’état de chargement puis les chiffres du jour et les envois', async () => {
    expect(ecran.querySelector('[aria-busy="true"]')).not.toBeNull();

    await repondreChiffresEtListe(
      pageDe([envoi('1', 'ENVOYEE', 'lea@exemple.fr'), envoi('2', 'ECHEC', 'karim@exemple.fr')]),
    );

    // Intl sépare les milliers par une espace fine insécable : on la remplace pour comparer.
    const chiffres = [...ecran.querySelectorAll('.valeur-chiffre')].map((p) =>
      p.textContent?.trim().replace(/\s/g, ' '),
    );
    expect(chiffres).toEqual(['1 284', '3', '12']);
    const lignes = ecran.querySelectorAll('tbody tr');
    expect(lignes).toHaveLength(2);
    expect(lignes[1].textContent).toContain('Échec');
    expect(lignes[1].textContent).toContain('karim@exemple.fr');
    expect(ecran.querySelector('.pied')?.textContent).toContain('1 à 2 sur 2 envois');
    expect(lignes[1].querySelector('a')?.getAttribute('href')).toBe('/envois/2');
  });

  it('doit demander les chiffres depuis minuit, heure locale', () => {
    const minuit = new Date();
    minuit.setHours(0, 0, 0, 0);

    const requete = http.expectOne((r) => r.url === URL_CHIFFRES);

    expect(requete.request.params.get('depuis')).toBe(minuit.toISOString());
    requete.flush({ envoyees: 0, enAttente: 0, enEchec: 0 });
    demandeDeListe().flush(pageDe([]));
  });

  it('doit afficher un état vide qui explique comment faire un premier envoi', async () => {
    await repondreChiffresEtListe(pageDe([]));

    expect(ecran.textContent).toContain("Aucun envoi pour l'instant.");
    expect(ecran.textContent).toContain('POST /v1/notifications');
  });

  it('doit filtrer par statut et proposer d’effacer les filtres quand rien ne correspond', async () => {
    await repondreChiffresEtListe(pageDe([envoi('1', 'ENVOYEE', 'lea@exemple.fr')]));

    bouton('Échecs').click();
    TestBed.tick();
    const requete = demandeDeListe();
    expect(requete.request.params.get('statut')).toBe('ECHEC');
    requete.flush(pageDe([]));
    await fixture.whenStable();

    expect(bouton('Échecs').getAttribute('aria-pressed')).toBe('true');
    expect(ecran.textContent).toContain('Aucun envoi ne correspond à ces filtres.');

    bouton('Effacer les filtres').click();
    TestBed.tick();
    const sansFiltre = demandeDeListe();
    expect(sansFiltre.request.params.has('statut')).toBe(false);
    sansFiltre.flush(pageDe([]));
  });

  it('doit chercher le destinataire après la pause de frappe et revenir à la première page', async () => {
    await repondreChiffresEtListe(pageDe([envoi('1', 'ENVOYEE', 'lea@exemple.fr')], 0, 45));
    bouton('Suivant').click();
    TestBed.tick();
    demandeDeListe().flush(pageDe([envoi('21', 'ENVOYEE', 'lea@exemple.fr')], 1, 45));
    await fixture.whenStable();

    const champ = ecran.querySelector<HTMLInputElement>('input[type="search"]')!;
    champ.value = 'karim';
    champ.dispatchEvent(new Event('input'));
    http.expectNone((r) => r.url === URL_LISTE);
    await new Promise((fin) => setTimeout(fin, DELAI_RECHERCHE_MS + 50));
    TestBed.tick();

    const requete = demandeDeListe();
    expect(requete.request.params.get('destinataire')).toBe('karim');
    expect(requete.request.params.get('page')).toBe('0');
    requete.flush(pageDe([]));
  });

  it('doit passer à la page suivante et bloquer Précédent sur la première page', async () => {
    await repondreChiffresEtListe(pageDe([envoi('1', 'ENVOYEE', 'lea@exemple.fr')], 0, 45));
    expect(bouton('Précédent').disabled).toBe(true);

    bouton('Suivant').click();
    TestBed.tick();

    const requete = demandeDeListe();
    expect(requete.request.params.get('page')).toBe('1');
    requete.flush(pageDe([envoi('21', 'ENVOYEE', 'lea@exemple.fr')], 1, 45));
    await fixture.whenStable();
    expect(ecran.querySelector('.pied')?.textContent).toContain('21 à 21 sur 45 envois');
    expect(bouton('Précédent').disabled).toBe(false);
  });

  it('doit garder la liste visible quand les chiffres du jour sont indisponibles', async () => {
    http
      .expectOne((r) => r.url === URL_CHIFFRES)
      .flush(null, { status: 500, statusText: 'Erreur' });
    demandeDeListe().flush(pageDe([envoi('1', 'ENVOYEE', 'lea@exemple.fr')]));
    await fixture.whenStable();

    expect(ecran.querySelector('.chiffres [role="alert"]')?.textContent).toContain(
      'Chiffres indisponibles.',
    );
    expect(ecran.querySelectorAll('.valeur-chiffre')[0].textContent?.trim()).toBe('–');
    expect(ecran.querySelectorAll('tbody tr')).toHaveLength(1);
  });

  it('doit afficher une erreur avec un bouton Réessayer qui relance le chargement', async () => {
    http.expectOne((r) => r.url === URL_CHIFFRES).flush({ envoyees: 0, enAttente: 0, enEchec: 0 });
    demandeDeListe().flush(null, { status: 500, statusText: 'Erreur' });
    await fixture.whenStable();

    expect(ecran.querySelector('[role="alert"]')?.textContent).toContain(
      'Impossible de charger les envois.',
    );

    bouton('Réessayer').click();
    TestBed.tick();
    demandeDeListe().flush(pageDe([]));
  });
});
