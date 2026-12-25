import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { Router, RouterLink, RouterLinkActive } from '@angular/router';

import { AuthService } from '../../features/auth/auth.service';
import { Logo } from '../logo/logo';

/** Cadre des pages du tableau de bord : barre latérale (logo, navigation, déconnexion) et contenu. */
@Component({
  selector: 'app-mise-en-page-tableau',
  imports: [Logo, RouterLink, RouterLinkActive],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './mise-en-page-tableau.html',
  styleUrl: './mise-en-page-tableau.scss',
})
export class MiseEnPageTableau {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  protected seDeconnecter(): void {
    this.auth.deconnecter();
    void this.router.navigateByUrl('/connexion');
  }
}
