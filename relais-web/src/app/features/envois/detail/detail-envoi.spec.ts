import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';

import { NotificationDetail } from '../notification.model';
import { DetailEnvoi } from './detail-envoi';

const ID = '0b9e4f3c-2a51-4d1e-9a77-5c1f0e2d8a10';

function detail(modifications: Partial<NotificationDetail> = {}): NotificationDetail {
  return {
    id: ID,
    canal: 'EMAIL',
    destinataire: 'karim@exemple.fr',
    sujet: 'Bienvenue',
    contenu: 'Merci pour votre inscription.',
    statut: 'ECHEC',
    creeLe: '2026-12-25T13:49:02Z',
    misAJourLe: '2026-12-25T13:53:10Z',
    cle: { nom: 'Site web', prefixe: 'rl_test_abcdef' },
    tentatives: [
      { numero: 1, statut: 'ECHEC', erreur: 'MailSendException', tenteeLe: '2026-12-25T13:49:03Z' },
      { numero: 2, statut: 'ECHEC', erreur: 'MailSendException', tenteeLe: '2026-12-25T13:50:03Z' },
    ],
    ...modifications,
  };
}

describe('DetailEnvoi', () => {
  let fixture: ComponentFixture<DetailEnvoi>;
  let http: HttpTestingController;
  let ecran: HTMLElement;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [DetailEnvoi],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    });
    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(DetailEnvoi);
    fixture.componentRef.setInput('id', ID);
    ecran = fixture.nativeElement as HTMLElement;
    // whenStable() attendrait la fin du chargement : tick() lance seulement la requête.
    TestBed.tick();
  });

  afterEach(() => http.verify());

  async function repondre(corps: NotificationDetail): Promise<void> {
    http.expectOne(`/dashboard/notifications/${ID}`).flush(corps);
    await fixture.whenStable();
  }

  function bouton(texte: string): HTMLButtonElement {
    return [...ecran.querySelectorAll('button')].find((b) => b.textContent?.trim() === texte)!;
  }

  it('doit afficher le chargement puis les informations et la clé d’API utilisée', async () => {
    expect(ecran.querySelector('[aria-busy="true"]')).not.toBeNull();

    await repondre(detail());

    expect(ecran.querySelector('h1')?.textContent).toContain('karim@exemple.fr');
    expect(ecran.querySelector('app-statut-badge')?.textContent).toContain('Échec');
    const infos = ecran.querySelector('.infos')?.textContent;
    expect(infos).toContain(ID);
    expect(infos).toContain('Email');
    expect(infos).toContain('Site web');
    expect(infos).toContain('rl_test_abcdef');
  });

  it('doit afficher chaque tentative avec sa date et son message d’erreur', async () => {
    await repondre(detail());

    const etapes = [...ecran.querySelectorAll('.etape')].map((e) => e.textContent ?? '');
    expect(etapes[0]).toContain("Demande reçue par l'API");
    expect(etapes[1]).toContain('Tentative 1 échouée');
    expect(etapes[1]).toContain('MailSendException');
    expect(ecran.querySelectorAll('.etape time')[1].getAttribute('datetime')).toBe(
      '2026-12-25T13:49:03Z',
    );
    expect(etapes.at(-1)).toContain('Envoi abandonné');
  });

  it('doit indiquer qu’un envoi sans tentative attend son premier essai', async () => {
    await repondre(detail({ statut: 'EN_ATTENTE', tentatives: [] }));

    expect(ecran.querySelector('.chronologie')?.textContent).toContain(
      'En attente du premier envoi',
    );
  });

  it('doit afficher la requête reçue en JSON et la copier', async () => {
    const ecrire = vi.fn().mockResolvedValue(undefined);
    Object.defineProperty(navigator, 'clipboard', {
      value: { writeText: ecrire },
      configurable: true,
    });
    await repondre(detail());

    expect(ecran.querySelector('pre')?.textContent).toContain(
      '"contenu": "Merci pour votre inscription."',
    );

    bouton('Copier').click();
    await fixture.whenStable();

    expect(JSON.parse(ecrire.mock.calls[0][0])).toEqual({
      canal: 'EMAIL',
      destinataire: 'karim@exemple.fr',
      sujet: 'Bienvenue',
      contenu: 'Merci pour votre inscription.',
    });
    expect(bouton('Copiée')).toBeDefined();
  });

  it('doit afficher « Envoi introuvable » pour un envoi inconnu ou d’un autre compte', async () => {
    http
      .expectOne(`/dashboard/notifications/${ID}`)
      .flush(null, { status: 404, statusText: 'Not Found' });
    await fixture.whenStable();

    expect(ecran.querySelector('[role="alert"]')?.textContent).toContain('Envoi introuvable');
  });

  it('doit proposer de réessayer quand le serveur répond une erreur', async () => {
    http
      .expectOne(`/dashboard/notifications/${ID}`)
      .flush(null, { status: 500, statusText: 'Erreur' });
    await fixture.whenStable();

    bouton('Réessayer').click();
    TestBed.tick();

    await repondre(detail());
    expect(ecran.querySelector('h1')?.textContent).toContain('karim@exemple.fr');
  });

  it('doit proposer « Réessayer maintenant » seulement pour un envoi en échec', async () => {
    await repondre(detail({ statut: 'ENVOYEE' }));

    expect(bouton('Réessayer maintenant')).toBeUndefined();
  });

  it('doit relancer l’envoi puis afficher qu’il est de nouveau en attente', async () => {
    await repondre(detail());

    bouton('Réessayer maintenant').click();
    TestBed.tick();
    expect(bouton('Relance…').disabled).toBe(true);

    const relance = http.expectOne(`/dashboard/notifications/${ID}/relance`);
    expect(relance.request.method).toBe('POST');
    relance.flush({ id: ID, statut: 'EN_ATTENTE' }, { status: 202, statusText: 'Accepted' });
    await fixture.whenStable();

    expect(ecran.querySelector('app-statut-badge')?.textContent).toContain('En attente');
    expect(bouton('Réessayer maintenant')).toBeUndefined();
    expect(ecran.textContent).toContain('Nouvel essai prévu');
    expect(ecran.querySelector('[aria-live="polite"]')?.textContent).toContain('Relance demandée');
  });

  it('doit expliquer le refus et recharger l’envoi quand il n’est plus en échec', async () => {
    await repondre(detail());

    bouton('Réessayer maintenant').click();
    TestBed.tick();
    http
      .expectOne(`/dashboard/notifications/${ID}/relance`)
      .flush(
        { title: 'Relance impossible', detail: 'Seul un envoi en échec peut être relancé' },
        { status: 409, statusText: 'Conflict' },
      );
    TestBed.tick();

    await repondre(detail({ statut: 'ENVOYEE' }));
    expect(ecran.querySelector('.erreur-relance')?.textContent).toContain(
      'Seul un envoi en échec peut être relancé',
    );
    expect(bouton('Réessayer maintenant')).toBeUndefined();
  });
});
