import { HttpErrorResponse } from '@angular/common/http';
import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  computed,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { rxResource, toSignal } from '@angular/core/rxjs-interop';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { map } from 'rxjs';

import { MiseEnPageTableau } from '../../shared/mise-en-page/mise-en-page-tableau';
import { depuis } from '../../shared/temps/temps-relatif';
import { lireErreursApi } from '../auth/erreurs-api';
import { codeDepuisNom, rendreEnMorceaux, variablesDe } from './gabarit';
import { DemandeModele, Modele } from './modele.model';
import { ModeleService } from './modele.service';

type Champ = 'nom' | 'code' | 'objet' | 'message';

/** Mêmes règles que ModeleRequest dans relais-api. */
const FORMAT_CODE = /^[a-z0-9]+(-[a-z0-9]+)*$/;

const MESSAGES: Record<Champ, Record<string, string>> = {
  nom: {
    required: 'Le nom du modèle est obligatoire.',
    maxlength: 'Le nom ne doit pas dépasser 100 caractères.',
  },
  code: {
    required: 'Le code est obligatoire.',
    maxlength: 'Le code ne doit pas dépasser 64 caractères.',
    pattern: 'Minuscules, chiffres et tirets seulement (ex. reset-mot-de-passe).',
  },
  objet: {
    required: "L'objet est obligatoire.",
    maxlength: "L'objet ne doit pas dépasser 255 caractères.",
  },
  message: {
    required: 'Le message est obligatoire.',
    maxlength: 'Le message ne doit pas dépasser 100 000 caractères.',
  },
};

/** Valeurs d'exemple de l'aperçu. Une variable inconnue affiche simplement son nom. */
const EXEMPLES: Record<string, string> = {
  prenom: 'Karim',
  nom: 'Lambert',
  email: 'karim@exemple.fr',
  lien: 'https://monappli.exemple/r/8k2',
  code: '482913',
  date: '12 janvier',
  heure: '14 h 30',
  montant: '49,90 €',
};

/** Adresse de l'API publique en local (voir README). */
const URL_API = 'http://localhost:8080/v1/notifications';

const VIDE = { nom: '', code: '', objet: '', message: '' };

/** Écran Modèles : liste avec recherche, éditeur, variables trouvées, aperçu et appel curl. */
@Component({
  selector: 'app-modeles-page',
  imports: [MiseEnPageTableau, ReactiveFormsModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './modeles-page.html',
  styleUrl: './modeles-page.scss',
})
export class ModelesPage {
  private readonly modeles = inject(ModeleService);
  private readonly fenetreSuppression =
    viewChild.required<ElementRef<HTMLDialogElement>>('fenetre');

  protected readonly lignesChargement = [1, 2, 3];
  protected readonly exempleVariable = '{{prenom}}';
  protected readonly liste = rxResource({ stream: () => this.modeles.lister() });

  protected readonly recherche = signal('');
  protected readonly modelesFiltres = computed(() => {
    const terme = this.recherche().trim().toLowerCase();
    const tous = this.liste.hasValue() ? this.liste.value().contenu : [];
    return terme
      ? tous.filter((m) => m.nom.toLowerCase().includes(terme) || m.code.includes(terme))
      : tous;
  });

  /** Le modèle ouvert dans l'éditeur, ou null en création comme quand rien n'est choisi. */
  protected readonly selection = signal<Modele | null>(null);
  protected readonly creation = signal(false);

  protected readonly formulaire = inject(NonNullableFormBuilder).group({
    nom: ['', [Validators.required, Validators.maxLength(100)]],
    code: ['', [Validators.required, Validators.maxLength(64), Validators.pattern(FORMAT_CODE)]],
    objet: ['', [Validators.required, Validators.maxLength(255)]],
    message: ['', [Validators.required, Validators.maxLength(100_000)]],
  });

  /** Valeurs du formulaire en signal : les variables, l'aperçu et l'appel se recalculent à chaque frappe. */
  private readonly valeurs = toSignal(
    this.formulaire.valueChanges.pipe(map(() => this.formulaire.getRawValue())),
    { initialValue: this.formulaire.getRawValue() },
  );

  protected readonly variables = computed(() =>
    variablesDe(this.valeurs().objet, this.valeurs().message),
  );
  protected readonly apercuObjet = computed(() => rendreEnMorceaux(this.valeurs().objet, EXEMPLES));
  protected readonly apercuMessage = computed(() =>
    rendreEnMorceaux(this.valeurs().message, EXEMPLES),
  );
  protected readonly appel = computed(() => {
    const corps = {
      canal: 'EMAIL',
      destinataire: 'karim@exemple.fr',
      modele: this.valeurs().code || 'code-du-modele',
      variables: Object.fromEntries(this.variables().map((v) => [v, EXEMPLES[v] ?? '…'])),
    };
    const json = JSON.stringify(corps, null, 2).replaceAll('\n', '\n  ');
    return [
      `curl ${URL_API} \\`,
      '  -H "Authorization: Bearer rl_live_…" \\',
      '  -H "Content-Type: application/json" \\',
      `  -d '${json}'`,
    ].join('\n');
  });

  protected readonly enregistrementEnCours = signal(false);
  protected readonly erreurGenerale = signal<string | null>(null);
  protected readonly erreursServeur = signal<Partial<Record<Champ, string>>>({});
  protected readonly copie = signal<'copiee' | 'impossible' | null>(null);
  protected readonly annonce = signal('');

  protected readonly suppressionEnCours = signal(false);
  protected readonly erreurSuppression = signal<string | null>(null);

  protected choisir(modele: Modele): void {
    this.selection.set(modele);
    this.creation.set(false);
    this.ouvrirDansLEditeur({
      nom: modele.nom,
      code: modele.code,
      objet: modele.objet,
      message: modele.message,
    });
  }

  protected nouveau(): void {
    this.selection.set(null);
    this.creation.set(true);
    this.ouvrirDansLEditeur(VIDE);
  }

  /** En création, le code suit le nom tant qu'il n'a pas été modifié à la main. */
  protected nomModifie(): void {
    const code = this.formulaire.controls.code;
    if (this.creation() && code.pristine) {
      code.setValue(codeDepuisNom(this.formulaire.controls.nom.value));
    }
  }

  protected enregistrer(): void {
    if (this.formulaire.invalid) {
      this.formulaire.markAllAsTouched();
      return;
    }
    const demande: DemandeModele = { ...this.formulaire.getRawValue(), canal: 'EMAIL' };
    const modele = this.selection();
    const appel = modele ? this.modeles.modifier(modele.id, demande) : this.modeles.creer(demande);
    this.enregistrementEnCours.set(true);
    this.effacerLesErreurs();
    appel.subscribe({
      next: (enregistre) => {
        this.enregistrementEnCours.set(false);
        this.choisir(enregistre);
        this.annonce.set(`Le modèle « ${enregistre.nom} » est enregistré.`);
        this.liste.reload();
      },
      error: (erreur: unknown) => {
        this.enregistrementEnCours.set(false);
        // 409 : le code est déjà pris. Le message s'affiche sous le champ code.
        if (erreur instanceof HttpErrorResponse && erreur.status === 409) {
          this.erreursServeur.set({ code: lireErreursApi(erreur).generale ?? undefined });
          return;
        }
        const erreurs = lireErreursApi(erreur);
        this.erreursServeur.set(erreurs.champs);
        this.erreurGenerale.set(erreurs.generale);
      },
    });
  }

  /** Message sous un champ : erreur de l'API, ou règle non respectée une fois le champ quitté. */
  protected erreur(champ: Champ): string | null {
    const serveur = this.erreursServeur()[champ];
    if (serveur) {
      return serveur;
    }
    const controle = this.formulaire.controls[champ];
    if (!controle.touched || controle.valid) {
      return null;
    }
    return MESSAGES[champ][Object.keys(controle.errors ?? {})[0]] ?? null;
  }

  protected async copierLAppel(): Promise<void> {
    try {
      await navigator.clipboard.writeText(this.appel());
      this.copie.set('copiee');
    } catch {
      this.copie.set('impossible');
    }
  }

  protected demanderLaSuppression(): void {
    this.erreurSuppression.set(null);
    this.fenetreSuppression().nativeElement.showModal();
  }

  protected annulerLaSuppression(): void {
    this.fenetreSuppression().nativeElement.close();
  }

  protected confirmerLaSuppression(): void {
    const modele = this.selection();
    if (!modele) {
      return;
    }
    this.suppressionEnCours.set(true);
    this.modeles.supprimer(modele.id).subscribe({
      next: () => {
        this.suppressionEnCours.set(false);
        this.fenetreSuppression().nativeElement.close();
        this.selection.set(null);
        this.annonce.set(`Le modèle « ${modele.nom} » est supprimé.`);
        this.liste.reload();
      },
      error: (erreur: unknown) => {
        this.suppressionEnCours.set(false);
        this.erreurSuppression.set(lireErreursApi(erreur).generale);
      },
    });
  }

  protected resume(modele: Modele): string {
    return `Email · modifié ${depuis(modele.modifieLe)}`;
  }

  private ouvrirDansLEditeur(valeurs: typeof VIDE): void {
    this.formulaire.reset(valeurs);
    this.effacerLesErreurs();
    this.copie.set(null);
  }

  private effacerLesErreurs(): void {
    this.erreurGenerale.set(null);
    this.erreursServeur.set({});
  }
}
