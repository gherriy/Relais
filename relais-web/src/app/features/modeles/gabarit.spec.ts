import { codeDepuisNom, rendreEnMorceaux, variablesDe } from './gabarit';

describe('gabarit', () => {
  it('doit trouver les variables de l’objet puis du message, sans doublon', () => {
    expect(variablesDe('{{prenom}}, votre code', 'Bonjour {{ prenom }}, voici {{code}}.')).toEqual([
      'prenom',
      'code',
    ]);
  });

  it('doit ignorer ce qui n’est pas une variable', () => {
    expect(variablesDe('{prenom} {{}} {{2fa}} {{nom complet}}')).toEqual([]);
  });

  it('doit découper le texte et remplacer les variables par les exemples', () => {
    expect(rendreEnMorceaux('Bonjour {{prenom}} !', { prenom: 'Karim' })).toEqual([
      { texte: 'Bonjour ', variable: false },
      { texte: 'Karim', variable: true },
      { texte: ' !', variable: false },
    ]);
  });

  it('doit afficher le nom d’une variable sans exemple', () => {
    expect(rendreEnMorceaux('{{ville}}', {})).toEqual([{ texte: 'ville', variable: true }]);
  });

  it('doit proposer un code lisible à partir du nom', () => {
    expect(codeDepuisNom('Réinitialiser le mot de passe !')).toBe('reinitialiser-le-mot-de-passe');
  });
});
