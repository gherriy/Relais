/** Temps écoulé en toutes lettres, utilisé dans les listes du tableau de bord. */
const TEMPS_RELATIF = new Intl.RelativeTimeFormat('fr-FR', { numeric: 'auto' });

/** « il y a 2 minutes », « hier », « il y a 3 mois »… */
export function depuis(iso: string, maintenant = Date.now()): string {
  const secondes = Math.round((new Date(iso).getTime() - maintenant) / 1000);
  const unites: [Intl.RelativeTimeFormatUnit, number][] = [
    ['year', 31_536_000],
    ['month', 2_592_000],
    ['day', 86_400],
    ['hour', 3_600],
    ['minute', 60],
  ];
  for (const [unite, duree] of unites) {
    if (Math.abs(secondes) >= duree) {
      return TEMPS_RELATIF.format(Math.round(secondes / duree), unite);
    }
  }
  return "à l'instant";
}
