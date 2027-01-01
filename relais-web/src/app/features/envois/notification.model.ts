/** Types de l'API pour les envois, alignés sur les DTO Java de relais-api. */
export type StatutNotification = 'EN_ATTENTE' | 'ENVOYEE' | 'ECHEC';

export type Canal = 'EMAIL';

/** Une ligne de la liste (NotificationResumeResponse). */
export interface NotificationResume {
  id: string;
  canal: Canal;
  destinataire: string;
  sujet: string;
  statut: StatutNotification;
  creeLe: string;
  misAJourLe: string;
}

export type StatutTentative = 'SUCCES' | 'ECHEC';

/** Une tentative d'envoi (TentativeResponse). */
export interface Tentative {
  numero: number;
  statut: StatutTentative;
  erreur: string | null;
  tenteeLe: string;
}

/** Détail d'un envoi (NotificationDetailResponse). */
export interface NotificationDetail {
  id: string;
  canal: Canal;
  destinataire: string;
  sujet: string;
  contenu: string;
  statut: StatutNotification;
  creeLe: string;
  misAJourLe: string;
  cle: { nom: string; prefixe: string };
  tentatives: Tentative[];
}

/** Réponse d'une relance acceptée (NotificationAccepteeResponse). */
export interface NotificationAcceptee {
  id: string;
  statut: StatutNotification;
}

/** Page de résultats (PageResponse). */
export interface Page<T> {
  contenu: T[];
  page: number;
  taille: number;
  totalElements: number;
  totalPages: number;
}

/** Chiffres du jour (StatistiquesResponse). */
export interface Statistiques {
  envoyees: number;
  enAttente: number;
  enEchec: number;
}

/** Filtres de la liste : une valeur null signifie « tous ». */
export interface FiltresEnvois {
  statut: StatutNotification | null;
  canal: Canal | null;
  destinataire: string;
  page: number;
}
