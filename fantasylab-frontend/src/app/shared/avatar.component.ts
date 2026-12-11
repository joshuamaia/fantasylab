import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';

const SKIN = ['#f3d2b3', '#e8b98f', '#d09a6c', '#b07a4f', '#8a5a36', '#5e3b22'];
const HAIR = ['#1b1b1b', '#3b2a1e', '#6b4a2b', '#a0743c', '#d6b370', '#7a7a7a'];

let sequence = 0;

/** Deterministic illustrated avatar (no photos): skin, hair and shirt derived from the player seed. */
@Component({
  selector: 'fl-avatar',
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: { '[style.width.px]': 'size()', '[style.height.px]': 'size()' },
  template: `
    <svg viewBox="0 0 64 64" width="100%" height="100%" aria-hidden="true">
      <defs>
        <clipPath [attr.id]="clipId"><circle cx="32" cy="32" r="32" /></clipPath>
      </defs>
      <g [attr.clip-path]="'url(#' + clipId + ')'">
        <rect width="64" height="64" [attr.fill]="background()" />
        <path d="M6 64 C8 48 20 44 32 44 C44 44 56 48 58 64 Z" [attr.fill]="primary()" />
        <path d="M24 44 L32 54 L40 44 Z" [attr.fill]="secondary()" />
        <rect x="27" y="36" width="10" height="10" rx="3" [attr.fill]="skin()" />
        <ellipse cx="32" cy="27" rx="12" ry="13.5" [attr.fill]="skin()" />
        @switch (hairStyle()) {
          @case (0) {
            <path d="M20 25 C20 13 44 13 44 25 C42 19 22 19 20 25 Z" [attr.fill]="hair()" />
          }
          @case (1) {
            <path d="M19 27 C17 10 47 10 45 27 C44 21 40 18 32 18 C24 18 20 21 19 27 Z" [attr.fill]="hair()" />
          }
          @case (2) {
            <circle cx="32" cy="16" r="9" [attr.fill]="hair()" />
            <path d="M20 24 C21 14 43 14 44 24 Z" [attr.fill]="hair()" />
          }
          @default {
            <path d="M21 22 C24 15 40 15 43 22 C38 19 26 19 21 22 Z" [attr.fill]="hair()" />
          }
        }
        @if (beard()) {
          <path d="M21 29 C22 40 42 40 43 29 C41 36 23 36 21 29 Z" [attr.fill]="hair()" opacity="0.85" />
        }
        <circle cx="27.5" cy="27.5" r="1.4" fill="#1d1d1d" />
        <circle cx="36.5" cy="27.5" r="1.4" fill="#1d1d1d" />
        <path d="M28.5 33.5 Q32 35.5 35.5 33.5" stroke="#5b3a29" stroke-width="1.3" fill="none" stroke-linecap="round" />
      </g>
    </svg>
  `,
  styles: [`:host { display: inline-block; border-radius: 50%; flex-shrink: 0; } svg { display: block; }`]
})
export class AvatarComponent {
  readonly seed = input(0);
  readonly primary = input('#1f9d55');
  readonly secondary = input('#ffffff');
  readonly size = input(40);

  protected readonly clipId = `fl-avatar-${++sequence}`;
  private readonly hash = computed(() => {
    let x = (this.seed() * 2654435761) >>> 0;
    x ^= x >>> 15;
    return x;
  });
  protected readonly skin = computed(() => SKIN[this.hash() % SKIN.length]);
  protected readonly hair = computed(() => HAIR[(this.hash() >>> 4) % HAIR.length]);
  protected readonly hairStyle = computed(() => (this.hash() >>> 8) % 4);
  protected readonly beard = computed(() => (this.hash() >>> 12) % 3 === 0);
  protected readonly background = computed(() => `color-mix(in srgb, ${this.primary()} 22%, #0f1a14)`);
}
