/** Types de l'API pour les clés, alignés sur les DTO Java de relais-api. */
export type Environnement = 'TEST' | 'LIVE';

/** Une clé de la liste (CleApiResponse) : jamais la valeur complète. */
export interface CleApi {
  id: string;
  nom: string;
  environnement: Environnement;
  prefixe: string;
  creeLe: string;
  derniereUtilisationLe: string | null;
  revoqueeLe: string | null;
}

/** Demande de création (CreationCleRequest). */
export interface CreationCle {
  nom: string;
  environnement: Environnement;
}

/** Réponse à la création (CleCreeeResponse) : le seul moment où la clé complète est connue. */
export interface CleCreee {
  id: string;
  nom: string;
  environnement: Environnement;
  prefixe: string;
  cle: string;
  creeLe: string;
}
