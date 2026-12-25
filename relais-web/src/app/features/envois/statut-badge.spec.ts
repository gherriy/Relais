import { TestBed } from '@angular/core/testing';

import { StatutNotification } from './notification.model';
import { StatutBadge } from './statut-badge';

describe('StatutBadge', () => {
  async function afficher(statut: StatutNotification): Promise<HTMLElement> {
    const fixture = TestBed.createComponent(StatutBadge);
    fixture.componentRef.setInput('statut', statut);
    await fixture.whenStable();
    return fixture.nativeElement.querySelector('.badge') as HTMLElement;
  }

  it.each([
    ['ENVOYEE', 'Envoyé', 'envoyee'],
    ['EN_ATTENTE', 'En attente', 'en_attente'],
    ['ECHEC', 'Échec', 'echec'],
  ] as const)('doit afficher %s avec un texte et une couleur', async (statut, texte, classe) => {
    const badge = await afficher(statut);

    expect(badge.textContent?.trim()).toBe(texte);
    expect(badge.classList).toContain('badge');
    expect(badge.classList).toContain(classe);
  });
});
