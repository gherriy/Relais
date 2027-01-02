import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';

import { DemandeModele } from './modele.model';
import { ModeleService } from './modele.service';

const DEMANDE: DemandeModele = {
  nom: 'Bienvenue',
  code: 'bienvenue',
  canal: 'EMAIL',
  objet: 'Bienvenue {{prenom}}',
  message: 'Merci {{prenom}} !',
};

describe('ModeleService', () => {
  let service: ModeleService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(ModeleService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('doit lister les modèles sur une seule page de 100', () => {
    service.lister().subscribe();

    const requete = http.expectOne((r) => r.url === '/dashboard/modeles');
    expect(requete.request.params.get('size')).toBe('100');
    requete.flush({ contenu: [], page: 0, taille: 100, totalElements: 0, totalPages: 0 });
  });

  it('doit créer avec POST et modifier avec PUT sur l’id du modèle', () => {
    service.creer(DEMANDE).subscribe();
    service.modifier('modele-1', DEMANDE).subscribe();

    const creation = http.expectOne({ method: 'POST', url: '/dashboard/modeles' });
    expect(creation.request.body).toEqual(DEMANDE);
    creation.flush({});
    http.expectOne({ method: 'PUT', url: '/dashboard/modeles/modele-1' }).flush({});
  });

  it('doit supprimer avec DELETE', () => {
    service.supprimer('modele-1').subscribe();

    http.expectOne({ method: 'DELETE', url: '/dashboard/modeles/modele-1' }).flush(null);
  });
});
