import { ChangeDetectionStrategy, Component } from '@angular/core';
import { RouterLink } from '@angular/router';

import { Logo } from '../../../shared/logo/logo';

/**
 * Mise en page commune aux écrans Connexion et Inscription : le formulaire à gauche, le panneau noir de
 * présentation à droite (placé sous le formulaire sur un écran étroit).
 */
@Component({
  selector: 'app-mise-en-page-auth',
  imports: [RouterLink, Logo],
  templateUrl: './mise-en-page-auth.html',
  styleUrl: './mise-en-page-auth.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class MiseEnPageAuth {}
