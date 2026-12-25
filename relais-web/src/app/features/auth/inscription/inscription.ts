import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';

import { AuthService } from '../auth.service';
import { lireErreursApi } from '../erreurs-api';
import { MiseEnPageAuth } from '../mise-en-page/mise-en-page-auth';

type ChampInscription = 'nomProjet' | 'email' | 'motDePasse';

/** Mêmes limites que InscriptionRequest dans relais-api. */
export const LONGUEUR_MIN_MOT_DE_PASSE = 12;

const MESSAGES: Record<ChampInscription, Record<string, string>> = {
  nomProjet: {
    required: 'Le nom du projet est obligatoire.',
    maxlength: 'Le nom du projet ne doit pas dépasser 100 caractères.',
  },
  email: {
    required: "L'email est obligatoire.",
    email: "L'email n'est pas valide.",
    maxlength: "L'email ne doit pas dépasser 255 caractères.",
  },
  motDePasse: {
    required: 'Le mot de passe est obligatoire.',
    minlength: `Le mot de passe doit contenir au moins ${LONGUEUR_MIN_MOT_DE_PASSE} caractères.`,
    maxlength: 'Le mot de passe ne doit pas dépasser 72 caractères.',
  },
};

@Component({
  selector: 'app-inscription',
  imports: [ReactiveFormsModule, RouterLink, MiseEnPageAuth],
  templateUrl: './inscription.html',
  styleUrl: './inscription.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class Inscription {
  private readonly auth = inject(AuthService);

  protected readonly longueurMin = LONGUEUR_MIN_MOT_DE_PASSE;
  protected readonly formulaire = inject(NonNullableFormBuilder).group({
    nomProjet: ['', [Validators.required, Validators.maxLength(100)]],
    email: ['', [Validators.required, Validators.email, Validators.maxLength(255)]],
    motDePasse: [
      '',
      [
        Validators.required,
        Validators.minLength(LONGUEUR_MIN_MOT_DE_PASSE),
        Validators.maxLength(72),
      ],
    ],
  });
  protected readonly envoiEnCours = signal(false);
  protected readonly erreurGenerale = signal<string | null>(null);
  protected readonly erreursServeur = signal<Record<string, string>>({});

  /** La clé de test complète : gardée en mémoire dans ce composant seulement, jamais stockée. */
  protected readonly cleApi = signal<string | null>(null);
  protected readonly copie = signal<'copiee' | 'impossible' | null>(null);

  protected creerCompte(): void {
    if (this.formulaire.invalid) {
      this.formulaire.markAllAsTouched();
      return;
    }
    this.envoiEnCours.set(true);
    this.erreurGenerale.set(null);
    this.erreursServeur.set({});
    const demande = this.formulaire.getRawValue();
    this.auth.inscrire(demande).subscribe({
      next: (reponse) => {
        // La clé s'affiche tout de suite. La connexion automatique ouvre le tableau de bord sans
        // redemander le mot de passe ; si elle échoue, le guard renverra vers l'écran de connexion.
        this.cleApi.set(reponse.cleApi);
        this.auth
          .connecter(demande.email, demande.motDePasse)
          .subscribe({ error: () => undefined });
      },
      error: (erreur: unknown) => {
        this.afficherErreur(erreur);
        this.envoiEnCours.set(false);
      },
    });
  }

  protected async copier(cle: string): Promise<void> {
    try {
      await navigator.clipboard.writeText(cle);
      this.copie.set('copiee');
    } catch {
      this.copie.set('impossible');
    }
  }

  /** Message sous le champ : erreur renvoyée par l'API, ou règle non respectée une fois le champ quitté. */
  protected erreur(champ: ChampInscription): string | null {
    const erreurServeur = this.erreursServeur()[champ];
    if (erreurServeur) {
      return erreurServeur;
    }
    const controle = this.formulaire.controls[champ];
    if (!controle.touched || controle.valid) {
      return null;
    }
    const regle = Object.keys(controle.errors ?? {})[0];
    return MESSAGES[champ][regle] ?? null;
  }

  protected motDePasseAssezLong(): boolean {
    return this.formulaire.controls.motDePasse.value.length >= LONGUEUR_MIN_MOT_DE_PASSE;
  }

  private afficherErreur(erreur: unknown): void {
    if (erreur instanceof HttpErrorResponse && erreur.status === 409) {
      // « Un compte existe déjà avec cet email » : l'erreur concerne le champ email.
      this.erreursServeur.set({ email: lireErreursApi(erreur).generale ?? '' });
      return;
    }
    const erreurs = lireErreursApi(erreur);
    this.erreursServeur.set(erreurs.champs);
    this.erreurGenerale.set(erreurs.generale);
  }
}
