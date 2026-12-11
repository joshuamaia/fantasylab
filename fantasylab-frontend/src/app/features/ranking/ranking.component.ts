import { Component, DestroyRef, OnInit, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { Observable } from 'rxjs';
import { SelectModule } from 'primeng/select';
import { SkeletonModule } from 'primeng/skeleton';
import { TableModule } from 'primeng/table';
import { TabsModule } from 'primeng/tabs';
import { ApiService } from '../../core/api.service';
import { AuthService } from '../../core/auth.service';
import { I18nService, MoneyPipe, NumberPipe, TranslatePipe } from '../../core/i18n/i18n.service';
import { Ranking, RankingRow } from '../../core/models';
import { SseService } from '../../core/sse.service';
import { StatusStore } from '../../core/status.store';
import { EmptyStateComponent } from '../../shared/ui.components';

type RankingType = 'general' | 'round' | 'patrimony';

@Component({
  selector: 'fl-ranking',
  imports: [FormsModule, SelectModule, SkeletonModule, TableModule, TabsModule, TranslatePipe, MoneyPipe, NumberPipe,
    EmptyStateComponent],
  template: `
    <div class="page">
      <header class="page-header">
        <div>
          <h1>{{ 'ranking.title' | t }}</h1>
          <p>{{ 'ranking.tieBreak' | t }}</p>
        </div>
        @if (type() === 'round') {
          <div class="actions">
            <p-select [options]="roundOptions()" optionLabel="label" optionValue="value" [ngModel]="round()"
                      (ngModelChange)="round.set($event); load()" />
          </div>
        }
      </header>

      <p-tabs [value]="type()" (valueChange)="select($any($event))">
        <p-tablist>
          <p-tab value="general"><i class="pi pi-trophy"></i>&nbsp;{{ 'ranking.general' | t }}</p-tab>
          <p-tab value="round"><i class="pi pi-calendar"></i>&nbsp;{{ 'ranking.round' | t }}</p-tab>
          <p-tab value="patrimony"><i class="pi pi-wallet"></i>&nbsp;{{ 'ranking.patrimony' | t }}</p-tab>
        </p-tablist>
      </p-tabs>

      @if (ranking(); as r) {
        @if (r.rows.length >= 3) {
          <section class="podium">
            @for (row of podium(); track row.teamId) {
              <div class="place" [attr.data-pos]="row.position" [class.me]="row.me">
                <span class="medal">{{ row.position }}</span>
                <strong class="ellipsis">{{ row.teamName }}</strong>
                <span class="muted small">{{ row.ownerName }}</span>
                <span class="value">{{ type() === 'patrimony' ? (row.patrimony | money) : (metric(row) | num) + ' pts' }}</span>
              </div>
            }
          </section>
        }

        <section class="card">
          <div class="card-title">
            <h2><i class="pi pi-list"></i>{{ 'ranking.' + type() | t }}
              @if (r.roundNumber) { · {{ 'common.roundN' | t: { n: r.roundNumber } }} }</h2>
            @if (r.live) { <span class="chip green live">{{ 'ranking.liveBadge' | t }}</span> }
          </div>
          <p-table [value]="r.rows" [tableStyle]="{ 'min-width': '44rem' }" [rowHover]="true">
            <ng-template #header>
              <tr>
                <th class="center">#</th>
                @if (type() === 'general') { <th class="center">{{ 'ranking.change' | t }}</th> }
                <th>{{ 'common.team' | t }}</th>
                <th class="right">{{ 'common.round' | t }}</th>
                <th class="right">{{ 'common.total' | t }}</th>
                <th class="right">{{ 'common.patrimony' | t }}</th>
              </tr>
            </ng-template>
            <ng-template #body let-row>
              <tr [class.me-row]="row.me">
                <td class="center"><span class="pos">{{ row.position }}</span></td>
                @if (type() === 'general') {
                  <td class="center">
                    @if (row.positionChange > 0) { <span class="move up"><i class="pi pi-caret-up"></i>{{ row.positionChange }}</span> }
                    @else if (row.positionChange < 0) { <span class="move down"><i class="pi pi-caret-down"></i>{{ -row.positionChange }}</span> }
                    @else { <span class="move muted">–</span> }
                  </td>
                }
                <td>
                  <span class="stack">
                    <strong>{{ row.teamName }} @if (row.me) { <span class="chip green">{{ 'common.you' | t }}</span> }</strong>
                    <span class="muted small">{{ row.ownerName }}</span>
                  </span>
                </td>
                <td class="right num" [class.strong]="type() === 'round'">{{ row.roundPoints | num }}</td>
                <td class="right num" [class.strong]="type() === 'general'">{{ row.totalPoints | num }}</td>
                <td class="right num" [class.strong]="type() === 'patrimony'">{{ row.patrimony | money }}</td>
              </tr>
            </ng-template>
            <ng-template #emptymessage>
              <tr><td colspan="6"><fl-empty icon="pi pi-trophy" [title]="'common.noData' | t" /></td></tr>
            </ng-template>
          </p-table>
        </section>
      } @else {
        <p-skeleton height="10rem" borderRadius="16px" />
        <p-skeleton height="24rem" borderRadius="16px" />
      }
    </div>
  `,
  styles: [`
    .podium { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 1rem; align-items: end; }
    .place { display: flex; flex-direction: column; align-items: center; gap: .25rem; padding: 1.25rem 1rem; text-align: center;
      border-radius: var(--fl-radius); background: var(--fl-surface); border: 1px solid var(--fl-border); min-width: 0; }
    .place[data-pos='1'] { order: 2; padding-top: 2rem; padding-bottom: 2rem;
      background: linear-gradient(160deg, color-mix(in srgb, #facc15 20%, var(--fl-surface)), var(--fl-surface)); }
    .place[data-pos='2'] { order: 1; }
    .place[data-pos='3'] { order: 3; }
    .place.me { border-color: var(--fl-primary); }
    .medal { width: 2.6rem; height: 2.6rem; border-radius: 50%; display: grid; place-items: center; font-weight: 900;
      font-size: 1.1rem; color: #3b2a00; background: #facc15; margin-bottom: .25rem; }
    [data-pos='2'] .medal { background: #cbd5e1; color: #1e293b; }
    [data-pos='3'] .medal { background: #d6a36b; color: #3b1f00; }
    .value { font-size: 1.25rem; font-weight: 800; color: var(--fl-primary); font-variant-numeric: tabular-nums; }
    .pos { display: inline-grid; place-items: center; width: 1.8rem; height: 1.8rem; border-radius: 8px; font-weight: 800;
      background: var(--fl-surface-3); }
    .move { display: inline-flex; align-items: center; font-weight: 700; font-size: .8rem; }
    .move.up { color: var(--fl-up); }
    .move.down { color: var(--fl-down); }
    @media (max-width: 640px) { .podium { grid-template-columns: 1fr; } .place { order: 0 !important; } }
  `]
})
export class RankingComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly auth = inject(AuthService);
  private readonly sse = inject(SseService);
  private readonly status = inject(StatusStore);
  private readonly destroyRef = inject(DestroyRef);
  private readonly i18n = inject(I18nService);

  protected readonly type = signal<RankingType>('general');
  protected readonly ranking = signal<Ranking | null>(null);
  protected readonly round = signal<number | null>(null);

  protected readonly podium = computed(() => (this.ranking()?.rows ?? []).slice(0, 3));
  protected readonly roundOptions = computed(() => {
    this.i18n.language();
    const current = this.status.market()?.currentRound ?? 1;
    const last = this.status.market()?.roundStatus === 'FINISHED' ? current : current - 1;
    return Array.from({ length: Math.max(last, 0) }, (_, i) => last - i)
      .map(n => ({ label: this.i18n.t('common.roundN', { n }), value: n as number | null }));
  });

  ngOnInit(): void {
    this.load();
    this.sse.on('RANKING_UPDATED', 'ROUND_FINISHED').pipe(takeUntilDestroyed(this.destroyRef)).subscribe(() => {
      if (this.type() === 'general' || this.type() === 'patrimony') {
        this.load();
      }
    });
  }

  protected select(type: RankingType): void {
    this.type.set(type);
    this.ranking.set(null);
    this.load();
  }

  protected load(): void {
    const requests: Record<RankingType, () => Observable<Ranking>> = {
      general: () => this.api.generalRanking(),
      round: () => this.api.roundRanking(this.round() ?? undefined),
      patrimony: () => this.api.patrimonyRanking()
    };
    requests[this.type()]().subscribe({
      next: r => {
        const teamId = this.auth.user()?.teamId;
        this.ranking.set({ ...r, rows: r.rows.map(row => ({ ...row, me: row.me || row.teamId === teamId })) });
        if (this.type() === 'round' && this.round() === null && r.roundNumber) {
          this.round.set(r.roundNumber);
        }
      },
      error: () => this.ranking.set({ type: this.type(), roundNumber: null, live: false, rows: [] })
    });
  }

  protected metric(row: RankingRow): number {
    return this.type() === 'round' ? row.roundPoints : row.totalPoints;
  }
}
