import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';

import { AuthService } from '../auth.service';
import { lireErreursApi } from '../erreurs-api';
import { MiseEnPageAuth } from '../mise-en-page/mise-en-page-auth';

type ChampConnexion = 'email' | 'motDePasse';

@Component({
  selector: 'app-connexion',
  imports: [ReactiveFormsModule, RouterLink, MiseEnPageAuth],
  templateUrl: './connexion.html',
  styleUrl: './connexion.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class Connexion {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  protected readonly formulaire = inject(NonNullableFormBuilder).group({
    email: ['', [Validators.required, Validators.email]],
    motDePasse: ['', Validators.required],
  });
  protected readonly envoiEnCours = signal(false);
  protected readonly erreurGenerale = signal<string | null>(null);

  protected seConnecter(): void {
    if (this.formulaire.invalid) {
      this.formulaire.markAllAsTouched();
      return;
    }
    this.envoiEnCours.set(true);
    this.erreurGenerale.set(null);
    const { email, motDePasse } = this.formulaire.getRawValue();
    this.auth.connecter(email, motDePasse).subscribe({
      next: () => void this.router.navigateByUrl('/envois'),
      error: (erreur: unknown) => {
        // Message neutre de l'API (« Email ou mot de passe incorrect ») : on ne dit pas lequel est faux.
        this.erreurGenerale.set(lireErreursApi(erreur).generale);
        this.envoiEnCours.set(false);
      },
    });
  }

  /** Message à afficher sous le champ, une fois que l'utilisateur l'a quitté ou a validé le formulaire. */
  protected erreur(champ: ChampConnexion): string | null {
    const controle = this.formulaire.controls[champ];
    if (!controle.touched || controle.valid) {
      return null;
    }
    if (controle.hasError('required')) {
      return champ === 'email' ? "L'email est obligatoire." : 'Le mot de passe est obligatoire.';
    }
    return "L'email n'est pas valide.";
  }
}
