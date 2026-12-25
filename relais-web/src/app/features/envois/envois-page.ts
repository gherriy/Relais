import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { Router } from '@angular/router';

import { AuthService } from '../auth/auth.service';
import { Logo } from '../../shared/logo/logo';

/** Page d'accueil protégée du tableau de bord. La liste des envois y sera ajoutée par REL-21. */
@Component({
  selector: 'app-envois-page',
  imports: [Logo],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <header class="entete">
      <app-logo />
      <button type="button" class="rl-bouton rl-bouton-clair" (click)="seDeconnecter()">
        Se déconnecter
      </button>
    </header>
    <main class="contenu">
      <h1 class="rl-titre">Envois</h1>
    </main>
  `,
  styles: `
    .entete {
      display: flex;
      align-items: center;
      justify-content: space-between;
      padding: 16px 24px;
      border-bottom: 1px solid var(--rl-bordure);
    }

    .contenu {
      padding: 32px 24px;
    }
  `,
})
export class EnvoisPage {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  protected seDeconnecter(): void {
    this.auth.deconnecter();
    void this.router.navigateByUrl('/connexion');
  }
}
