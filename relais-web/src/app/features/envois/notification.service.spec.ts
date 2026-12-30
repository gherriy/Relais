import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';

import { NotificationService } from './notification.service';

describe('NotificationService', () => {
  let service: NotificationService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(NotificationService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('doit envoyer seulement la page quand aucun filtre n’est rempli', () => {
    service.lister({ statut: null, canal: null, destinataire: '  ', page: 0 }).subscribe();

    const requete = http.expectOne((r) => r.url === '/dashboard/notifications');
    expect(requete.request.params.keys()).toEqual(['page', 'size']);
    expect(requete.request.params.get('size')).toBe('20');
    requete.flush({ contenu: [], page: 0, taille: 20, totalElements: 0, totalPages: 0 });
  });

  it('doit envoyer les filtres remplis, avec la recherche sans espaces autour', () => {
    service
      .lister({ statut: 'ECHEC', canal: 'EMAIL', destinataire: ' client ', page: 2 })
      .subscribe();

    const requete = http.expectOne((r) => r.url === '/dashboard/notifications');
    expect(requete.request.params.get('statut')).toBe('ECHEC');
    expect(requete.request.params.get('canal')).toBe('EMAIL');
    expect(requete.request.params.get('destinataire')).toBe('client');
    expect(requete.request.params.get('page')).toBe('2');
    requete.flush({ contenu: [], page: 2, taille: 20, totalElements: 0, totalPages: 0 });
  });

  it('doit demander le détail d’un envoi par son identifiant', () => {
    service.detail('0b9e4f3c-2a51-4d1e-9a77-5c1f0e2d8a10').subscribe();

    http.expectOne('/dashboard/notifications/0b9e4f3c-2a51-4d1e-9a77-5c1f0e2d8a10').flush({});
  });

  it('doit demander les chiffres depuis l’instant donné au format ISO', () => {
    service.statistiques(new Date('2026-12-24T23:00:00Z')).subscribe();

    const requete = http.expectOne((r) => r.url === '/dashboard/notifications/statistiques');
    expect(requete.request.params.get('depuis')).toBe('2026-12-24T23:00:00.000Z');
    requete.flush({ envoyees: 0, enAttente: 0, enEchec: 0 });
  });

  it('doit relancer un envoi par un POST sans corps', () => {
    service.relancer('0b9e4f3c-2a51-4d1e-9a77-5c1f0e2d8a10').subscribe();

    const requete = http.expectOne(
      '/dashboard/notifications/0b9e4f3c-2a51-4d1e-9a77-5c1f0e2d8a10/relance',
    );
    expect(requete.request.method).toBe('POST');
    expect(requete.request.body).toBeNull();
    requete.flush({ id: '0b9e4f3c-2a51-4d1e-9a77-5c1f0e2d8a10', statut: 'EN_ATTENTE' });
  });
});
