import {
  ChangeDetectionStrategy,
  Component,
  computed,
  inject,
  linkedSignal,
  signal,
} from '@angular/core';
import { rxResource, toObservable, toSignal } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { debounceTime, distinctUntilChanged } from 'rxjs';

import { MiseEnPageTableau } from '../../shared/mise-en-page/mise-en-page-tableau';
import { Canal, FiltresEnvois, StatutNotification } from './notification.model';
import { NotificationService, TAILLE_PAGE } from './notification.service';
import { StatutBadge } from './statut-badge';

/** Temps d'attente après la dernière frappe avant de lancer la recherche. */
export const DELAI_RECHERCHE_MS = 300;

const FILTRES_STATUT: { valeur: StatutNotification | null; libelle: string }[] = [
  { valeur: null, libelle: 'Tous' },
  { valeur: 'ENVOYEE', libelle: 'Envoyés' },
  { valeur: 'EN_ATTENTE', libelle: 'En attente' },
  { valeur: 'ECHEC', libelle: 'Échecs' },
];

const LIBELLES_CANAL: Record<Canal, string> = { EMAIL: 'Email' };

const HEURE = new Intl.DateTimeFormat('fr-FR', { hour: '2-digit', minute: '2-digit' });
const JOUR_ET_HEURE = new Intl.DateTimeFormat('fr-FR', {
  day: 'numeric',
  month: 'short',
  hour: '2-digit',
  minute: '2-digit',
});
const NOMBRE = new Intl.NumberFormat('fr-FR');

/** Minuit aujourd'hui, à l'heure locale du navigateur. */
function minuitAujourdhui(): Date {
  const minuit = new Date();
  minuit.setHours(0, 0, 0, 0);
  return minuit;
}

/** Écran Envois : chiffres du jour et liste paginée des envois du compte, avec recherche et filtres. */
@Component({
  selector: 'app-envois-page',
  imports: [MiseEnPageTableau, RouterLink, StatutBadge],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './envois-page.html',
  styleUrl: './envois-page.scss',
})
export class EnvoisPage {
  private readonly notifications = inject(NotificationService);

  protected readonly filtresStatut = FILTRES_STATUT;
  protected readonly libellesCanal = LIBELLES_CANAL;
  protected readonly lignesChargement = [1, 2, 3, 4, 5];

  protected readonly statut = signal<StatutNotification | null>(null);
  protected readonly canal = signal<Canal | null>(null);
  protected readonly recherche = signal('');

  /** La recherche part 300 ms après la dernière frappe, pour ne pas appeler l'API à chaque lettre. */
  private readonly rechercheDifferee = toSignal(
    toObservable(this.recherche).pipe(debounceTime(DELAI_RECHERCHE_MS), distinctUntilChanged()),
    { initialValue: '' },
  );

  /** Revient à la première page dès qu'un filtre change. */
  protected readonly page = linkedSignal({
    source: () => [this.statut(), this.canal(), this.rechercheDifferee()],
    computation: () => 0,
  });

  private readonly filtres = computed<FiltresEnvois>(() => ({
    statut: this.statut(),
    canal: this.canal(),
    destinataire: this.rechercheDifferee(),
    page: this.page(),
  }));

  /** Relancée automatiquement à chaque changement de filtre ou de page. */
  protected readonly envois = rxResource({
    params: () => this.filtres(),
    stream: ({ params }) => this.notifications.lister(params),
  });

  protected readonly statistiques = rxResource({
    stream: () => this.notifications.statistiques(minuitAujourdhui()),
  });

  protected readonly filtreActif = computed(
    () => this.statut() !== null || this.canal() !== null || this.rechercheDifferee().trim() !== '',
  );

  /** Texte du pied de liste, par exemple « 1 à 20 sur 134 envois ». */
  protected readonly resumePage = computed(() => {
    // value() lève une erreur quand le chargement a échoué : on vérifie d'abord hasValue().
    if (!this.envois.hasValue() || this.envois.value().totalElements === 0) {
      return '';
    }
    const page = this.envois.value();
    const premier = page.page * TAILLE_PAGE + 1;
    const dernier = premier + page.contenu.length - 1;
    const total = NOMBRE.format(page.totalElements);
    return `${premier} à ${dernier} sur ${total} envoi${page.totalElements > 1 ? 's' : ''}`;
  });

  protected readonly pagePrecedentePossible = computed(() => this.page() > 0);
  protected readonly pageSuivantePossible = computed(() => {
    if (!this.envois.hasValue()) {
      return false;
    }
    const page = this.envois.value();
    return page.page + 1 < page.totalPages;
  });

  protected changerCanal(valeur: string): void {
    this.canal.set(valeur === 'EMAIL' ? 'EMAIL' : null);
  }

  protected effacerLesFiltres(): void {
    this.statut.set(null);
    this.canal.set(null);
    this.recherche.set('');
  }

  protected formaterNombre(valeur: number): string {
    return NOMBRE.format(valeur);
  }

  /** Heure seule pour un envoi du jour, sinon la date et l'heure. */
  protected formaterDate(iso: string): string {
    const date = new Date(iso);
    return date >= minuitAujourdhui() ? HEURE.format(date) : JOUR_ET_HEURE.format(date);
  }
}
