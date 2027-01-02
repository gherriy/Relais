import { Routes } from '@angular/router';

import { authGuard } from './features/auth/auth.guard';

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'envois' },
  {
    path: 'connexion',
    title: 'Connexion · Relais',
    loadComponent: () => import('./features/auth/connexion/connexion').then((m) => m.Connexion),
  },
  {
    path: 'inscription',
    title: 'Créer un compte · Relais',
    loadComponent: () =>
      import('./features/auth/inscription/inscription').then((m) => m.Inscription),
  },
  {
    path: 'envois',
    title: 'Envois · Relais',
    canActivate: [authGuard],
    loadComponent: () => import('./features/envois/envois-page').then((m) => m.EnvoisPage),
  },
  {
    path: 'envois/:id',
    title: "Détail d'un envoi · Relais",
    canActivate: [authGuard],
    loadComponent: () => import('./features/envois/detail/detail-envoi').then((m) => m.DetailEnvoi),
  },
  {
    path: 'modeles',
    title: 'Modèles · Relais',
    canActivate: [authGuard],
    loadComponent: () => import('./features/modeles/modeles-page').then((m) => m.ModelesPage),
  },
  {
    path: 'cles',
    title: "Clés d'API · Relais",
    canActivate: [authGuard],
    loadComponent: () => import('./features/cles/cles-page').then((m) => m.ClesPage),
  },
  { path: '**', redirectTo: 'envois' },
];
