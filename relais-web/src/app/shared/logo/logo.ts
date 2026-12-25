import { ChangeDetectionStrategy, Component } from '@angular/core';

/** Logo Relais de la maquette : le mot tracé en noir et le point bleu. */
@Component({
  selector: 'app-logo',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <svg viewBox="-8 2 158 49" fill="none" width="90" height="28" role="img" aria-label="Relais">
      <g stroke="currentColor" stroke-width="4.2" stroke-linecap="round" stroke-linejoin="round">
        <path d="M0 43V12H11C25 12 25 29 11 29H0M11 29L23 43" />
        <path d="M31 32H53C53 17 31 17 31 32Q31 47 52 42" />
        <path d="M62 10V36Q62 43 68 43" />
        <ellipse cx="85" cy="32.5" rx="10.5" ry="11.5" />
        <path d="M95.5 22V43M105 23V43" />
        <path d="M129 24C123 19 114 22 114 27C114 33 130 31 130 37C130 43 120 46 113 41" />
      </g>
      <path d="M105 14H105.15" stroke="currentColor" stroke-width="5.2" stroke-linecap="round" />
      <circle cx="141" cy="40" r="4.8" fill="var(--rl-accent)" />
    </svg>
  `,
})
export class Logo {}
