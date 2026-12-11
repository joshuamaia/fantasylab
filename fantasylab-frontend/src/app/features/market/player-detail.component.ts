import { Location } from '@angular/common';
import { Component, computed, effect, inject, input, signal } from '@angular/core';
import { ButtonModule } from 'primeng/button';
import { ChartModule } from 'primeng/chart';
import { SkeletonModule } from 'primeng/skeleton';
import { TableModule } from 'primeng/table';
import { ApiService } from '../../core/api.service';
import { I18nService, MoneyPipe, NumberPipe, TranslatePipe } from '../../core/i18n/i18n.service';
import { Attributes, PlayerDetail } from '../../core/models';
import { ThemeService } from '../../core/theme.service';
import { AvatarComponent } from '../../shared/avatar.component';
import { baseChartOptions, lineDataset } from '../../shared/charts';
import { CrestComponent } from '../../shared/crest.component';
import {
  EmptyStateComponent, PlayerStatusComponent, PointsComponent, PositionBadgeComponent, VariationComponent
} from '../../shared/ui.components';

@Component({
  selector: 'fl-player-detail',
  imports: [
    ButtonModule, ChartModule, SkeletonModule, TableModule, TranslatePipe, MoneyPipe, NumberPipe, AvatarComponent,
    CrestComponent, PositionBadgeComponent, PlayerStatusComponent, VariationComponent, PointsComponent,
    EmptyStateComponent
  ],
  template: `
    <div class="page">
      <div>
        <button pButton type="button" icon="pi pi-arrow-left" [text]="true" severity="secondary"
                [label]="'common.close' | t" (click)="back()"></button>
      </div>
      @if (detail(); as d) {
        <section class="card hero" [style.--club]="d.player.club.primaryColor">
          <fl-avatar [seed]="d.player.avatarSeed" [primary]="d.player.club.primaryColor"
                     [secondary]="d.player.club.secondaryColor" [size]="96" />
          <div class="stack">
            <span class="row"><fl-position [position]="d.player.position" /><fl-status [status]="d.player.status" /></span>
            <h1>{{ d.player.name }}</h1>
            <span class="row muted"><fl-crest [club]="d.player.club" [size]="20" />{{ d.player.club.name }} ·
              {{ 'player.shirt' | t: { n: d.player.shirtNumber } }} · {{ 'player.years' | t: { n: d.player.age } }}</span>
          </div>
          <span class="spacer"></span>
          <div class="figures">
            <div><span class="muted small">{{ 'common.price' | t }}</span><strong>{{ d.player.price | money }}</strong>
              <fl-variation [value]="d.player.variation" /></div>
            <div><span class="muted small">{{ 'common.average' | t }}</span><strong>{{ d.player.averageScore | num }}</strong></div>
            <div><span class="muted small">{{ 'common.total' | t }}</span><strong>{{ d.player.totalScore | num }}</strong></div>
            <div><span class="muted small">{{ 'common.games' | t }}</span><strong>{{ d.player.gamesPlayed }}</strong></div>
          </div>
        </section>

        <div class="grid grid-2">
          <section class="card">
            <div class="card-title"><h2><i class="pi pi-sliders-h"></i>{{ 'player.attributes' | t }}</h2>
              <span class="chip green">{{ 'player.attr.overall' | t }} {{ d.attributes.overall }}</span></div>
            <div class="attrs">
              @for (attr of attributes(d.attributes); track attr.key) {
                <div class="attr">
                  <span>{{ 'player.attr.' + attr.key | t }}</span>
                  <div class="bar"><span [style.width.%]="attr.value"></span></div>
                  <strong class="num">{{ attr.value }}</strong>
                </div>
              }
            </div>
          </section>
          <section class="card">
            <div class="card-title"><h2><i class="pi pi-chart-line"></i>{{ 'player.priceHistory' | t }}</h2></div>
            @if (d.priceHistory.length) {
              <p-chart type="line" [data]="priceChart()" [options]="chartOptions()" height="230px" />
            } @else {
              <fl-empty icon="pi pi-chart-line" [title]="'common.noData' | t" />
            }
          </section>
        </div>

        <section class="card">
          <div class="card-title"><h2><i class="pi pi-star"></i>{{ 'player.scores' | t }}</h2></div>
          <p-table [value]="d.scores" [tableStyle]="{ 'min-width': '40rem' }">
            <ng-template #header>
              <tr>
                <th>{{ 'common.round' | t }}</th><th class="right">{{ 'common.points' | t }}</th>
                <th class="right">Min</th><th class="right">{{ 'event.GOAL' | t }}</th>
                <th class="right">{{ 'event.ASSIST' | t }}</th><th class="right">{{ 'event.GOALKEEPER_SAVE' | t }}</th>
                <th class="right">{{ 'event.YELLOW_CARD' | t }}</th><th class="right">{{ 'event.RED_CARD' | t }}</th>
              </tr>
            </ng-template>
            <ng-template #body let-s>
              <tr>
                <td>{{ 'common.roundN' | t: { n: s.roundNumber } }}</td>
                <td class="right"><fl-points [value]="s.points" /></td>
                <td class="right num">{{ s.minutesPlayed }}'</td>
                <td class="right num">{{ s.goals }}</td>
                <td class="right num">{{ s.assists }}</td>
                <td class="right num">{{ s.saves }}</td>
                <td class="right num">{{ s.yellowCards }}</td>
                <td class="right num">{{ s.redCards }}</td>
              </tr>
            </ng-template>
            <ng-template #emptymessage>
              <tr><td colspan="8"><fl-empty icon="pi pi-star" [title]="'common.noData' | t" /></td></tr>
            </ng-template>
          </p-table>
        </section>
      } @else if (failed()) {
        <div class="card"><fl-empty icon="pi pi-exclamation-triangle" [title]="'errors.NOT_FOUND' | t" /></div>
      } @else {
        <p-skeleton height="9rem" borderRadius="16px" />
        <div class="grid grid-2"><p-skeleton height="16rem" borderRadius="16px" /><p-skeleton height="16rem" borderRadius="16px" /></div>
      }
    </div>
  `,
  styles: [`
    .hero { display: flex; align-items: center; gap: 1.25rem; flex-wrap: wrap;
      background: linear-gradient(120deg, color-mix(in srgb, var(--club) 22%, var(--fl-surface)), var(--fl-surface) 60%); }
    .hero h1 { font-size: 1.8rem; font-weight: 800; }
    .figures { display: flex; gap: 1.75rem; flex-wrap: wrap; }
    .figures div { display: flex; flex-direction: column; }
    .figures strong { font-size: 1.35rem; font-variant-numeric: tabular-nums; }
    .attrs { display: flex; flex-direction: column; gap: .7rem; }
    .attr { display: grid; grid-template-columns: 8rem 1fr 2.5rem; align-items: center; gap: .75rem; font-size: .85rem; }
    .bar { height: 8px; border-radius: 8px; background: var(--fl-surface-3); overflow: hidden; }
    .bar span { display: block; height: 100%; border-radius: 8px; background: linear-gradient(90deg, #16b364, #6de6a5); }
    .attr strong { text-align: right; }
  `]
})
export class PlayerDetailComponent {
  private readonly api = inject(ApiService);
  private readonly location = inject(Location);
  private readonly theme = inject(ThemeService);
  private readonly i18n = inject(I18nService);

  readonly id = input.required<string>();
  protected readonly detail = signal<PlayerDetail | null>(null);
  protected readonly failed = signal(false);

  protected readonly priceChart = computed(() => {
    const history = this.detail()?.priceHistory ?? [];
    this.i18n.language();
    const labels = history.length ? ['R0', ...history.map(p => `R${p.roundNumber}`)] : [];
    const values = history.length ? [Number(history[0].oldPrice), ...history.map(p => Number(p.newPrice))] : [];
    return { labels, datasets: [lineDataset(this.i18n.t('common.price'), values)] };
  });

  protected readonly chartOptions = computed(() => {
    this.theme.theme();
    return baseChartOptions();
  });

  constructor() {
    effect(() => {
      const id = Number(this.id());
      this.detail.set(null);
      this.failed.set(false);
      this.api.player(id).subscribe({ next: d => this.detail.set(d), error: () => this.failed.set(true) });
    });
  }

  protected attributes(a: Attributes): { key: string; value: number }[] {
    const keys: (keyof Attributes)[] = ['attack', 'defense', 'creativity', 'finishing', 'goalkeeping', 'discipline', 'involvement'];
    return keys.map(key => ({ key, value: a[key] }));
  }

  protected back(): void {
    this.location.back();
  }
}
