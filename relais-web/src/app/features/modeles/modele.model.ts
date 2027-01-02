/** Types de l'API pour les modèles, alignés sur les DTO Java de relais-api. */
export type CanalModele = 'EMAIL';

/** Un modèle du compte (ModeleResponse). */
export interface Modele {
  id: string;
  nom: string;
  code: string;
  canal: CanalModele;
  objet: string;
  message: string;
  variables: string[];
  creeLe: string;
  modifieLe: string;
}

/** Création ou modification complète (ModeleRequest). */
export interface DemandeModele {
  nom: string;
  code: string;
  canal: CanalModele;
  objet: string;
  message: string;
}
