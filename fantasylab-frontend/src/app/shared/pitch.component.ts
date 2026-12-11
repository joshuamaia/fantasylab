import { ChangeDetectionStrategy, Component, computed, input, output } from '@angular/core';
import { MoneyPipe, NumberPipe, TranslatePipe } from '../core/i18n/i18n.service';
import { Club, PlayerStatus, Position, PositionMap } from '../core/models';
import { AvatarComponent } from './avatar.component';

export interface PitchPlayer {
  id: number;
  name: string;
  club: Club;
  position: Position;
  avatarSeed: number;
  price?: number | null;
  points?: number | null;
  captain: boolean;
  status?: PlayerStatus;
}

interface Slot {
  key: string;
  position: Position;
  player: PitchPlayer | null;
}

/** Football pitch that lays players out by formation (FW → MID → FB/CB → GK) with empty slots. */
@Component({
  selector: 'fl-pitch',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [AvatarComponent, TranslatePipe, MoneyPipe, NumberPipe],
  template: `
    <div class="pitch" [class.compact]="compact()">
      <div class="markings" aria-hidden="true">
        <span class="half"></span><span class="circle"></span><span class="spot"></span>
        <span class="box top"></span><span class="box bottom"></span>
        <span class="small-box top"></span><span class="small-box bottom"></span>
      </div>
      @for (row of rows(); track $index) {
        <div class="row">
          @for (slot of row; track slot.key) {
            @if (slot.player; as p) {
              <button type="button" class="slot filled" [class.selected]="p.id === selectedId()"
                      [class.out]="p.status === 'INJURED' || p.status === 'SUSPENDED'"
                      [disabled]="!interactive()" (click)="playerClick.emit(p)" [attr.data-player]="p.id">
                <span class="avatar-wrap">
                  <fl-avatar [seed]="p.avatarSeed" [primary]="p.club.primaryColor" [secondary]="p.club.secondaryColor"
                             [size]="compact() ? 38 : 52" />
                  @if (p.captain) { <span class="captain" [title]="'common.captain' | t">C</span> }
                  <span class="shirt" [style.background]="p.club.primaryColor" [style.color]="p.club.secondaryColor">
                    {{ p.club.shortName }}
                  </span>
                </span>
                <span class="name">{{ shortName(p.name) }}</span>
                @if (showPoints() && p.points !== null && p.points !== undefined) {
                  <span class="tag" [class.neg]="p.points < 0">{{ p.points | num }}</span>
                } @else if (p.price !== null && p.price !== undefined) {
                  <span class="tag price">{{ p.price | money }}</span>
                }
              </button>
            } @else {
              <button type="button" class="slot empty" [disabled]="!interactive()" (click)="emptyClick.emit(slot.position)">
                <span class="plus"><i class="pi pi-plus"></i></span>
                <span class="name">{{ 'positionShort.' + slot.position | t }}</span>
              </button>
            }
          }
        </div>
      }
    </div>
  `,
  styleUrl: './pitch.component.scss'
})
export class PitchComponent {
  readonly players = input<PitchPlayer[]>([]);
  readonly slots = input<PositionMap>({});
  readonly selectedId = input<number | null>(null);
  readonly showPoints = input(false);
  readonly interactive = input(true);
  readonly compact = input(false);
  readonly playerClick = output<PitchPlayer>();
  readonly emptyClick = output<Position>();

  protected readonly rows = computed<Slot[][]>(() => {
    const slots = this.slots();
    const byPosition = (position: Position): Slot[] => {
      const players = this.players().filter(p => p.position === position);
      const count = Math.max(slots[position] ?? 0, 0);
      return Array.from({ length: count }, (_, i) => ({
        key: `${position}-${i}`,
        position,
        player: players[i] ?? null
      }));
    };
    const fullBacks = byPosition('FULLBACK');
    const centreBacks = byPosition('DEFENDER');
    const half = Math.ceil(fullBacks.length / 2);
    const defence = [...fullBacks.slice(0, half), ...centreBacks, ...fullBacks.slice(half)];
    return [byPosition('FORWARD'), byPosition('MIDFIELDER'), defence, byPosition('GOALKEEPER')].filter(row => row.length > 0);
  });

  protected shortName(name: string): string {
    const parts = name.split(' ');
    return parts.length > 1 ? `${parts[0][0]}. ${parts.slice(1).join(' ')}` : name;
  }
}
