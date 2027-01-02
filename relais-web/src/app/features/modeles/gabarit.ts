/**
 * Même règle que Gabarit.java dans relais-api : {{nom}}, avec des espaces tolérés ({{ nom }}).
 * L'aperçu affiché ici correspond donc exactement au message que l'API enverra.
 */
const VARIABLE = /\{\{\s*([A-Za-z_][A-Za-z0-9_]*)\s*\}\}/g;

/** Un bout de texte de l'aperçu : texte fixe, ou valeur d'exemple d'une variable (surlignée). */
export interface Morceau {
  texte: string;
  variable: boolean;
}

/** Noms des variables des textes, dans l'ordre de première apparition et sans doublon. */
export function variablesDe(...textes: string[]): string[] {
  const noms = new Set<string>();
  for (const texte of textes) {
    for (const trouvee of texte.matchAll(VARIABLE)) {
      noms.add(trouvee[1]);
    }
  }
  return [...noms];
}

/** Découpe le texte en morceaux, chaque variable remplacée par sa valeur. */
export function rendreEnMorceaux(texte: string, valeurs: Record<string, string>): Morceau[] {
  const morceaux: Morceau[] = [];
  let position = 0;
  for (const trouvee of texte.matchAll(VARIABLE)) {
    if (trouvee.index > position) {
      morceaux.push({ texte: texte.slice(position, trouvee.index), variable: false });
    }
    morceaux.push({ texte: valeurs[trouvee[1]] ?? trouvee[1], variable: true });
    position = trouvee.index + trouvee[0].length;
  }
  if (position < texte.length) {
    morceaux.push({ texte: texte.slice(position), variable: false });
  }
  return morceaux;
}

/** « Réinitialiser le mot de passe » devient « reinitialiser-le-mot-de-passe ». */
export function codeDepuisNom(nom: string): string {
  return nom
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, '-')
    .slice(0, 64)
    .replace(/^-+|-+$/g, '');
}
