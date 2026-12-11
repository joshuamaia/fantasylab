import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { Club } from '../core/models';

let sequence = 0;

/**
 * Original, generated SVG crest for a fictional club: a shield filled with the club colors
 * and a pattern (stripes, halves, sash, chevron, hoops, quarters, cross or plain) plus its acronym.
 */
@Component({
  selector: 'fl-crest',
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: { class: 'fl-crest', '[style.width.px]': 'size()', '[style.height.px]': 'size() * 1.15' },
  template: `
    <svg viewBox="0 0 100 115" role="img" [attr.aria-label]="club()?.name" width="100%" height="100%">
      <defs>
        <clipPath [attr.id]="clipId">
          <path [attr.d]="shield" />
        </clipPath>
      </defs>
      <g [attr.clip-path]="'url(#' + clipId + ')'">
        <rect x="0" y="0" width="100" height="115" [attr.fill]="primary()" />
        @switch (pattern()) {
          @case ('stripes') {
            @for (x of [12, 36, 60, 84]; track x) {
              <rect [attr.x]="x" y="0" width="12" height="115" [attr.fill]="secondary()" />
            }
          }
          @case ('halves') {
            <rect x="50" y="0" width="50" height="115" [attr.fill]="secondary()" />
          }
          @case ('sash') {
            <polygon points="-10,10 20,-10 110,95 80,125" [attr.fill]="secondary()" />
          }
          @case ('chevron') {
            <polygon points="0,30 50,62 100,30 100,52 50,84 0,52" [attr.fill]="secondary()" />
          }
          @case ('hoops') {
            @for (y of [18, 46, 74, 102]; track y) {
              <rect x="0" [attr.y]="y" width="100" height="14" [attr.fill]="secondary()" />
            }
          }
          @case ('quarters') {
            <rect x="50" y="0" width="50" height="57" [attr.fill]="secondary()" />
            <rect x="0" y="57" width="50" height="58" [attr.fill]="secondary()" />
          }
          @case ('cross') {
            <rect x="40" y="0" width="20" height="115" [attr.fill]="secondary()" />
            <rect x="0" y="40" width="100" height="20" [attr.fill]="secondary()" />
          }
          @default {
            <rect x="0" y="0" width="100" height="22" [attr.fill]="secondary()" />
          }
        }
        <rect x="14" y="76" width="72" height="22" rx="4" fill="rgba(0,0,0,0.45)" />
      </g>
      <path [attr.d]="shield" fill="none" stroke="rgba(255,255,255,0.85)" stroke-width="4" />
      <text x="50" y="92" text-anchor="middle" font-family="Inter, system-ui, sans-serif" font-weight="800"
            font-size="17" fill="#ffffff" letter-spacing="1">{{ club()?.shortName }}</text>
    </svg>
  `,
  styles: [`:host { display: inline-block; flex-shrink: 0; } svg { display: block; filter: drop-shadow(0 2px 3px rgba(0,0,0,.25)); }`]
})
export class CrestComponent {
  readonly club = input<Club | null | undefined>(null);
  readonly size = input(32);

  protected readonly clipId = `fl-crest-${++sequence}`;
  protected readonly shield = 'M50 3 L95 14 L95 55 C95 85 74 103 50 112 C26 103 5 85 5 55 L5 14 Z';
  protected readonly primary = computed(() => this.club()?.primaryColor ?? '#1f9d55');
  protected readonly secondary = computed(() => this.club()?.secondaryColor ?? '#ffffff');
  protected readonly pattern = computed(() => this.club()?.crestPattern ?? 'plain');
}
