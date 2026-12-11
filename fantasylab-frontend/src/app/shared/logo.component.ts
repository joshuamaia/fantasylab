import { ChangeDetectionStrategy, Component, input } from '@angular/core';

/** FantasyLab mark: a lab flask whose liquid is a pitch, with a ball bubble. Original artwork. */
@Component({
  selector: 'fl-logo',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <span class="mark" [style.width.px]="size()" [style.height.px]="size()">
      <svg viewBox="0 0 48 48" width="100%" height="100%" aria-hidden="true">
        <defs>
          <linearGradient id="fl-logo-bg" x1="0" y1="0" x2="1" y2="1">
            <stop offset="0" stop-color="#2fd37a" />
            <stop offset="1" stop-color="#0f8a4a" />
          </linearGradient>
        </defs>
        <rect width="48" height="48" rx="13" fill="url(#fl-logo-bg)" />
        <path d="M19 9 H29 M21 9 V19 L12 35 C10.5 38 12.5 40 15.5 40 H32.5 C35.5 40 37.5 38 36 35 L27 19 V9"
              fill="none" stroke="#ffffff" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round" />
        <path d="M15.2 30 H32.8 L35.4 35 C36.4 37 35.2 38.2 33 38.2 H15 C12.8 38.2 11.6 37 12.6 35 Z" fill="#ffffff" opacity="0.92" />
        <line x1="24" y1="30" x2="24" y2="38.2" stroke="#16a35a" stroke-width="1.2" />
        <circle cx="24" cy="34.2" r="2" fill="none" stroke="#16a35a" stroke-width="1.2" />
        <circle cx="26.5" cy="22.5" r="3.2" fill="#ffffff" />
        <circle cx="21" cy="17" r="1.6" fill="#ffffff" opacity="0.8" />
      </svg>
    </span>
    @if (withText()) {
      <span class="word">Fantasy<b>Lab</b></span>
    }
  `,
  styles: [`
    :host { display: inline-flex; align-items: center; gap: .6rem; }
    .mark { display: inline-block; filter: drop-shadow(0 4px 10px rgba(22, 163, 90, .35)); }
    svg { display: block; }
    .word { font-weight: 700; font-size: 1.25rem; letter-spacing: -.02em; color: var(--fl-text); }
    .word b { color: var(--fl-primary); font-weight: 800; }
  `]
})
export class LogoComponent {
  readonly size = input(36);
  readonly withText = input(true);
}
