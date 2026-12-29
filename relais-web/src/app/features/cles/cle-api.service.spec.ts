import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';

import { CleApiService } from './cle-api.service';

describe('CleApiService', () => {
  let service: CleApiService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(CleApiService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('doit lister les clés de la page demandée', () => {
    service.lister(1).subscribe();

    const requete = http.expectOne((r) => r.url === '/dashboard/cles');
    expect(requete.request.params.get('page')).toBe('1');
    expect(requete.request.params.get('size')).toBe('20');
    requete.flush({ contenu: [], page: 1, taille: 20, totalElements: 0, totalPages: 0 });
  });

  it('doit créer une clé avec son nom et son mode', () => {
    service.creer({ nom: 'Site web', environnement: 'LIVE' }).subscribe();

    const requete = http.expectOne('/dashboard/cles');
    expect(requete.request.method).toBe('POST');
    expect(requete.request.body).toEqual({ nom: 'Site web', environnement: 'LIVE' });
    requete.flush({});
  });

  it('doit révoquer une clé par son identifiant', () => {
    service.revoquer('0b9e4f3c').subscribe();

    const requete = http.expectOne('/dashboard/cles/0b9e4f3c');
    expect(requete.request.method).toBe('DELETE');
    requete.flush(null, { status: 204, statusText: 'No Content' });
  });
});
