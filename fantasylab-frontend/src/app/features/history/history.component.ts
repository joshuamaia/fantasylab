import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ChartModule } from 'primeng/chart';
import { PaginatorModule, PaginatorState } from 'primeng/paginator';
import { SelectModule } from 'primeng/select';
import { SkeletonModule } from 'primeng/skeleton';
import { TableModule } from 'primeng/table';
import { TabsModule } from 'primeng/tabs';
import { ApiService } from '../../core/api.service';
import { AuthService } from '../../core/auth.service';
import { I18nService, MoneyPipe, NumberPipe, TranslatePipe } from '../../core/i18n/i18n.service';
import { LineupHistory, Match, MatchEvent, Page, PricePoint, TeamRoundHistory } from '../../core/models';
import { ThemeService } from '../../core/theme.service';
import { barDataset, baseChartOptions, lineDataset, snapshotToPitch } from '../../shared/charts';
import { CrestComponent } from '../../shared/crest.component';
import { PitchComponent } from '../../shared/pitch.component';
import { EmptyStateComponent, PointsComponent, PositionBadgeComponent } from '../../shared/ui.components';

const EVENTS_PAGE = 20;

@Component({
  selector: 'fl-history',
  imports: [
    FormsModule, RouterLink, ChartModule, PaginatorModule, SelectModule, SkeletonModule, TableModule, TabsModule,
    TranslatePipe, MoneyPipe, NumberPipe, CrestComponent, PitchComponent, EmptyStateComponent, PointsComponent,
    PositionBadgeComponent
  ],
  templateUrl: './history.component.html',
  styleUrl: './history.component.scss'
})
export class HistoryComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly theme = inject(ThemeService);
  protected readonly auth = inject(AuthService);
  protected readonly i18n = inject(I18nService);

  protected readonly tab = signal('rounds');
  protected readonly rounds = signal<TeamRoundHistory[] | null>(null);
  protected readonly lineups = signal<LineupHistory[]>([]);
  protected readonly lineupRound = signal<number | null>(null);
  protected readonly events = signal<Page<MatchEvent> | null>(null);
  protected readonly eventRound = signal<number | null>(null);
  protected readonly eventPage = signal(0);
  protected readonly results = signal<Match[]>([]);
  protected readonly pricePlayer = signal<number | null>(null);
  protected readonly prices = signal<PricePoint[]>([]);

  protected readonly selectedLineup = computed(() =>
    this.lineups().find(l => l.roundNumber === this.lineupRound()) ?? null);
  protected readonly lineupPitch = computed(() => snapshotToPitch(this.selectedLineup()?.players ?? []));
  protected readonly lineupSlots = computed(() => {
    const counts: Record<string, number> = {};
    (this.selectedLineup()?.players ?? []).forEach(p => counts[p.position] = (counts[p.position] ?? 0) + 1);
    return counts;
  });

  protected readonly roundOptions = computed(() => {
    this.i18n.language();
    return (this.rounds() ?? []).map(r => ({ label: this.i18n.t('common.roundN', { n: r.roundNumber }), value: r.roundNumber }));
  });
  protected readonly eventRoundOptions = computed(() => [
    { label: this.i18n.t('history.allRounds'), value: null as number | null },
    ...this.roundOptions().map(o => ({ label: o.label, value: o.value as number | null }))
  ]);
  protected readonly playerOptions = computed(() => {
    const seen = new Map<number, string>();
    [...this.lineups()].reverse().forEach(l => l.players.forEach(p => seen.set(p.playerId, p.playerName)));
    return [...seen.entries()].map(([value, label]) => ({ label, value }))
      .sort((a, b) => a.label.localeCompare(b.label));
  });

  protected readonly resultsByRound = computed(() => {
    const groups = new Map<number, Match[]>();
    this.results().forEach(m => groups.set(m.roundNumber, [...(groups.get(m.roundNumber) ?? []), m]));
    return [...groups.entries()].sort((a, b) => b[0] - a[0]).map(([round, matches]) => ({ round, matches }));
  });

  protected readonly pointsChart = computed(() => {
    this.i18n.language();
    const rounds = this.rounds() ?? [];
    return {
      labels: rounds.map(r => `R${r.roundNumber}`),
      datasets: [barDataset(this.i18n.t('common.points'), rounds.map(r => Number(r.points)))]
    };
  });
  protected readonly positionChart = computed(() => {
    this.i18n.language();
    const rounds = this.rounds() ?? [];
    return {
      labels: rounds.map(r => `R${r.roundNumber}`),
      datasets: [lineDataset(this.i18n.t('history.position'), rounds.map(r => r.position ?? 0), '#38bdf8')]
    };
  });
  protected readonly priceChart = computed(() => {
    const history = this.prices();
    this.i18n.language();
    return {
      labels: history.length ? ['R0', ...history.map(p => `R${p.roundNumber}`)] : [],
      datasets: [lineDataset(this.i18n.t('common.price'),
        history.length ? [Number(history[0].oldPrice), ...history.map(p => Number(p.newPrice))] : [])]
    };
  });
  protected readonly barOptions = computed(() => {
    this.theme.theme();
    return baseChartOptions({ suggestedMin: 0 });
  });
  protected readonly positionOptions = computed(() => {
    this.theme.theme();
    const options = baseChartOptions() as { scales: { y: Record<string, unknown> } };
    options.scales.y = { ...options.scales.y, reverse: true, min: 1, ticks: { ...(options.scales.y['ticks'] as object), stepSize: 1 } };
    return options;
  });
  protected readonly lineOptions = computed(() => {
    this.theme.theme();
    return baseChartOptions();
  });

  ngOnInit(): void {
    this.api.roundHistory().subscribe(r => this.rounds.set(r));
    this.api.lineupHistory().subscribe(l => {
      this.lineups.set(l);
      if (l.length) {
        this.lineupRound.set(Math.max(...l.map(x => x.roundNumber)));
      }
      const first = this.playerOptions()[0];
      if (first) {
        this.selectPricePlayer(first.value);
      }
    });
    this.api.results().subscribe(r => this.results.set(r));
    this.loadEvents();
  }

  protected loadEvents(): void {
    this.api.events({ round: this.eventRound(), page: this.eventPage(), size: EVENTS_PAGE })
      .subscribe(page => this.events.set(page));
  }

  protected onEventRound(round: number | null): void {
    this.eventRound.set(round);
    this.eventPage.set(0);
    this.loadEvents();
  }

  protected onEventPage(state: PaginatorState): void {
    this.eventPage.set(state.page ?? 0);
    this.loadEvents();
  }

  protected selectPricePlayer(id: number | null): void {
    this.pricePlayer.set(id);
    if (id !== null) {
      this.api.priceHistory(id).subscribe(p => this.prices.set(p));
    }
  }
}
