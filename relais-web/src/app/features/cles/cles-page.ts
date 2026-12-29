import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  computed,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';

import { MiseEnPageTableau } from '../../shared/mise-en-page/mise-en-page-tableau';
import { lireErreursApi } from '../auth/erreurs-api';
import { CleApi, CleCreee, Environnement } from './cle-api.model';
import { CleApiService } from './cle-api.service';

/** Mêmes limites que CreationCleRequest dans relais-api. */
const LONGUEUR_MAX_NOM = 100;

const MESSAGES_NOM: Record<string, string> = {
  required: 'Le nom de la clé est obligatoire.',
  maxlength: `Le nom de la clé ne doit pas dépasser ${LONGUEUR_MAX_NOM} caractères.`,
};

const LIBELLES_MODE: Record<Environnement, string> = { TEST: 'Test', LIVE: 'Production' };

const DATE_COURTE = new Intl.DateTimeFormat('fr-FR', { day: 'numeric', month: 'short' });
const TEMPS_RELATIF = new Intl.RelativeTimeFormat('fr-FR', { numeric: 'auto' });

/** « il y a 2 minutes », « hier », « il y a 3 mois »… */
function depuis(iso: string, maintenant = Date.now()): string {
  const secondes = Math.round((new Date(iso).getTime() - maintenant) / 1000);
  const unites: [Intl.RelativeTimeFormatUnit, number][] = [
    ['year', 31_536_000],
    ['month', 2_592_000],
    ['day', 86_400],
    ['hour', 3_600],
    ['minute', 60],
  ];
  for (const [unite, duree] of unites) {
    if (Math.abs(secondes) >= duree) {
      return TEMPS_RELATIF.format(Math.round(secondes / duree), unite);
    }
  }
  return "à l'instant";
}

/** Écran Clés d'API : liste, création (clé affichée une seule fois) et révocation confirmée. */
@Component({
  selector: 'app-cles-page',
  imports: [MiseEnPageTableau, ReactiveFormsModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './cles-page.html',
  styleUrl: './cles-page.scss',
})
export class ClesPage {
  private readonly cles = inject(CleApiService);
  private readonly fenetreRevocation = viewChild.required<ElementRef<HTMLDialogElement>>('fenetre');

  protected readonly libellesMode = LIBELLES_MODE;
  protected readonly lignesChargement = [1, 2, 3];

  protected readonly page = signal(0);
  protected readonly liste = rxResource({
    params: () => this.page(),
    stream: ({ params }) => this.cles.lister(params),
  });

  // Création
  protected readonly formulaireOuvert = signal(false);
  protected readonly formulaire = inject(NonNullableFormBuilder).group({
    nom: ['', [Validators.required, Validators.maxLength(LONGUEUR_MAX_NOM)]],
    environnement: ['TEST' as Environnement, Validators.required],
  });
  protected readonly creationEnCours = signal(false);
  protected readonly erreurCreation = signal<string | null>(null);
  protected readonly erreurNomServeur = signal<string | null>(null);

  /** La clé complète : gardée en mémoire dans ce composant seulement, jamais stockée. */
  protected readonly nouvelleCle = signal<CleCreee | null>(null);
  protected readonly copie = signal<'copiee' | 'impossible' | null>(null);

  // Révocation
  protected readonly cleARevoquer = signal<CleApi | null>(null);
  protected readonly revocationEnCours = signal(false);
  protected readonly erreurRevocation = signal<string | null>(null);
  protected readonly annonce = signal('');

  protected readonly pageSuivantePossible = computed(
    () => this.liste.hasValue() && this.liste.value().page + 1 < this.liste.value().totalPages,
  );

  protected ouvrirLeFormulaire(): void {
    this.formulaireOuvert.set(true);
  }

  protected fermerLeFormulaire(): void {
    this.formulaireOuvert.set(false);
    this.formulaire.reset();
    this.erreurCreation.set(null);
    this.erreurNomServeur.set(null);
  }

  protected creer(): void {
    if (this.formulaire.invalid) {
      this.formulaire.markAllAsTouched();
      return;
    }
    this.creationEnCours.set(true);
    this.erreurCreation.set(null);
    this.erreurNomServeur.set(null);
    this.cles.creer(this.formulaire.getRawValue()).subscribe({
      next: (cle) => {
        this.creationEnCours.set(false);
        this.nouvelleCle.set(cle);
        this.copie.set(null);
        this.fermerLeFormulaire();
        this.page.set(0);
        this.liste.reload();
      },
      error: (erreur: unknown) => {
        this.creationEnCours.set(false);
        const erreurs = lireErreursApi(erreur);
        this.erreurNomServeur.set(erreurs.champs['nom'] ?? null);
        this.erreurCreation.set(erreurs.generale);
      },
    });
  }

  /** Message sous le champ nom : erreur de l'API, ou règle non respectée une fois le champ quitté. */
  protected erreurNom(): string | null {
    if (this.erreurNomServeur()) {
      return this.erreurNomServeur();
    }
    const controle = this.formulaire.controls.nom;
    if (!controle.touched || controle.valid) {
      return null;
    }
    return MESSAGES_NOM[Object.keys(controle.errors ?? {})[0]] ?? null;
  }

  protected async copierLaCle(valeur: string): Promise<void> {
    try {
      await navigator.clipboard.writeText(valeur);
      this.copie.set('copiee');
    } catch {
      this.copie.set('impossible');
    }
  }

  protected masquerLaNouvelleCle(): void {
    this.nouvelleCle.set(null);
  }

  protected demanderLaRevocation(cle: CleApi): void {
    this.cleARevoquer.set(cle);
    this.erreurRevocation.set(null);
    this.fenetreRevocation().nativeElement.showModal();
  }

  protected annulerLaRevocation(): void {
    this.fenetreRevocation().nativeElement.close();
  }

  /** Appelé quand la fenêtre se ferme, y compris avec la touche Échap. */
  protected fenetreFermee(): void {
    this.cleARevoquer.set(null);
  }

  protected confirmerLaRevocation(): void {
    const cle = this.cleARevoquer();
    if (!cle) {
      return;
    }
    this.revocationEnCours.set(true);
    this.cles.revoquer(cle.id).subscribe({
      next: () => {
        this.revocationEnCours.set(false);
        this.annonce.set(`La clé « ${cle.nom} » est révoquée.`);
        // Une clé révoquée ne sert plus à rien : on n'affiche plus sa valeur.
        if (this.nouvelleCle()?.id === cle.id) {
          this.nouvelleCle.set(null);
        }
        this.fenetreRevocation().nativeElement.close();
        this.liste.reload();
      },
      error: (erreur: unknown) => {
        this.revocationEnCours.set(false);
        this.erreurRevocation.set(lireErreursApi(erreur).generale);
      },
    });
  }

  protected derniereUtilisation(cle: CleApi): string {
    return cle.derniereUtilisationLe ? depuis(cle.derniereUtilisationLe) : 'Jamais';
  }

  protected dateDeRevocation(cle: CleApi): string {
    return DATE_COURTE.format(new Date(cle.revoqueeLe!));
  }
}
