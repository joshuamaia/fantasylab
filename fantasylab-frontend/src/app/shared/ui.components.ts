import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { MoneyPipe, NumberPipe, TranslatePipe } from '../core/i18n/i18n.service';
import { PlayerStatus, Position } from '../core/models';

/** Price variation with arrow and semantic colour. */
@Component({
  selector: 'fl-variation',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [NumberPipe],
  template: `
    <span class="var" [class.up]="value() > 0" [class.down]="value() < 0">
      @if (value() > 0) { <i class="pi pi-arrow-up-right"></i> }
      @else if (value() < 0) { <i class="pi pi-arrow-down-right"></i> }
      @else { <i class="pi pi-minus"></i> }
      {{ absolute() | num }}
    </span>
  `,
  styles: [`
    .var { display: inline-flex; align-items: center; gap: .25rem; font-weight: 600; font-variant-numeric: tabular-nums;
      color: var(--fl-muted); font-size: .85rem; }
    .var i { font-size: .7rem; }
    .up { color: var(--fl-up); }
    .down { color: var(--fl-down); }
  `]
})
export class VariationComponent {
  readonly value = input<number>(0);
  protected readonly absolute = computed(() => Math.abs(Number(this.value() ?? 0)));
}

/** Coloured position chip (GOL/LAT/ZAG/MEI/ATA). */
@Component({
  selector: 'fl-position',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [TranslatePipe],
  template: `<span class="pos" [attr.data-pos]="position()" [title]="'position.' + position() | t">{{ 'positionShort.' + position() | t }}</span>`,
  styles: [`
    .pos { display: inline-block; min-width: 2.6rem; text-align: center; padding: .15rem .4rem; border-radius: 6px;
      font-size: .7rem; font-weight: 800; letter-spacing: .04em; color: #fff; }
    [data-pos='GOALKEEPER'] { background: #d97706; }
    [data-pos='FULLBACK'] { background: #0891b2; }
    [data-pos='DEFENDER'] { background: #2563eb; }
    [data-pos='MIDFIELDER'] { background: #7c3aed; }
    [data-pos='FORWARD'] { background: #dc2626; }
  `]
})
export class PositionBadgeComponent {
  readonly position = input.required<Position>();
}

/** Player availability indicator. */
@Component({
  selector: 'fl-status',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [TranslatePipe],
  template: `
    <span class="status" [attr.data-status]="status()" [title]="'status.' + status() | t">
      <i class="pi" [class]="icon()"></i>
      @if (!compact()) { <span>{{ 'status.' + status() | t }}</span> }
    </span>
  `,
  styles: [`
    .status { display: inline-flex; align-items: center; gap: .3rem; font-size: .78rem; font-weight: 600; }
    .status i { font-size: .8rem; }
    [data-status='AVAILABLE'] { color: var(--fl-up); }
    [data-status='DOUBTFUL'] { color: #f59e0b; }
    [data-status='INJURED'] { color: var(--fl-down); }
    [data-status='SUSPENDED'] { color: #a855f7; }
  `]
})
export class PlayerStatusComponent {
  readonly status = input.required<PlayerStatus>();
  readonly compact = input(false);
  protected readonly icon = computed(() => ({
    AVAILABLE: 'pi pi-check-circle',
    DOUBTFUL: 'pi pi-question-circle',
    INJURED: 'pi pi-plus-circle',
    SUSPENDED: 'pi pi-ban'
  }[this.status()]));
}

/** Empty state with icon, title and optional message/actions. */
@Component({
  selector: 'fl-empty',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="empty">
      <span class="icon"><i class="pi" [class]="icon()"></i></span>
      <strong>{{ title() }}</strong>
      @if (message()) { <p>{{ message() }}</p> }
      <ng-content />
    </div>
  `,
  styles: [`
    .empty { display: flex; flex-direction: column; align-items: center; text-align: center; gap: .5rem; padding: 2.5rem 1rem;
      color: var(--fl-muted); }
    .icon { width: 3.5rem; height: 3.5rem; border-radius: 50%; display: grid; place-items: center;
      background: var(--fl-primary-soft); color: var(--fl-primary); font-size: 1.4rem; margin-bottom: .25rem; }
    .icon i { font-size: 1.4rem; }
    strong { color: var(--fl-text); font-size: 1.05rem; }
    p { margin: 0; max-width: 28rem; }
  `]
})
export class EmptyStateComponent {
  readonly icon = input('pi pi-inbox');
  readonly title = input('');
  readonly message = input('');
}

/** KPI tile used in dashboards and admin. */
@Component({
  selector: 'fl-stat',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="stat" [class.accent]="accent()">
      <span class="icon"><i class="pi" [class]="icon()"></i></span>
      <div class="body">
        <span class="label">{{ label() }}</span>
        <span class="value">{{ value() }}</span>
        @if (hint()) { <span class="hint">{{ hint() }}</span> }
        <ng-content />
      </div>
    </div>
  `,
  styles: [`
    .stat { display: flex; gap: .9rem; align-items: center; padding: 1.1rem 1.2rem; border-radius: var(--fl-radius);
      background: var(--fl-surface); border: 1px solid var(--fl-border); height: 100%; }
    .stat.accent { background: linear-gradient(135deg, #16a35a, #0d7a43); border-color: transparent; color: #fff; }
    .stat.accent .label, .stat.accent .hint { color: rgba(255,255,255,.8); }
    .stat.accent .value { color: #fff; }
    .stat.accent .icon { background: rgba(255,255,255,.18); color: #fff; }
    .icon { width: 2.75rem; height: 2.75rem; border-radius: 12px; display: grid; place-items: center; flex-shrink: 0;
      background: var(--fl-primary-soft); color: var(--fl-primary); }
    .icon i { font-size: 1.15rem; }
    .body { display: flex; flex-direction: column; min-width: 0; }
    .label { font-size: .78rem; color: var(--fl-muted); text-transform: uppercase; letter-spacing: .05em; font-weight: 600; }
    .value { font-size: 1.45rem; font-weight: 800; color: var(--fl-text); font-variant-numeric: tabular-nums; line-height: 1.25; }
    .hint { font-size: .8rem; color: var(--fl-muted); }
  `]
})
export class StatCardComponent {
  readonly icon = input('pi pi-chart-line');
  readonly label = input('');
  readonly value = input<string | number>('');
  readonly hint = input('');
  readonly accent = input(false);
}

/** Signed points value, coloured. */
@Component({
  selector: 'fl-points',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [NumberPipe],
  template: `<span class="pts" [class.neg]="(value() ?? 0) < 0" [class.pos]="(value() ?? 0) > 0">{{ value() | num }}</span>`,
  styles: [`
    .pts { font-weight: 700; font-variant-numeric: tabular-nums; }
    .pos { color: var(--fl-up); }
    .neg { color: var(--fl-down); }
  `]
})
export class PointsComponent {
  readonly value = input<number | null | undefined>(0);
}

export const SHARED_PIPES = [TranslatePipe, MoneyPipe, NumberPipe];
