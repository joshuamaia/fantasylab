import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { ButtonModule } from 'primeng/button';
import { DialogModule } from 'primeng/dialog';
import { SkeletonModule } from 'primeng/skeleton';
import { TableModule } from 'primeng/table';
import { TabsModule } from 'primeng/tabs';
import { ApiService } from '../../core/api.service';
import { I18nService, TranslatePipe } from '../../core/i18n/i18n.service';
import { Championship, Match, MatchDetail, Round, Standing } from '../../core/models';
import { NotifyService } from '../../core/notify.service';
import { CrestComponent } from '../../shared/crest.component';
import { EmptyStateComponent, PointsComponent, PositionBadgeComponent } from '../../shared/ui.components';

@Component({
  selector: 'fl-championship',
  imports: [
    ButtonModule, DialogModule, SkeletonModule, TableModule, TabsModule, TranslatePipe,
    CrestComponent, EmptyStateComponent, PointsComponent, PositionBadgeComponent
  ],
  templateUrl: './championship.component.html',
  styleUrl: './championship.component.scss'
})
export class ChampionshipComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly notify = inject(NotifyService);
  protected readonly i18n = inject(I18nService);

  protected readonly championship = signal<Championship | null>(null);
  protected readonly standings = signal<Standing[]>([]);
  protected readonly rounds = signal<Round[]>([]);
  protected readonly roundNumber = signal(1);
  protected readonly detail = signal<MatchDetail | null>(null);
  protected readonly detailOpen = signal(false);
  protected readonly tab = signal<string>('standings');

  protected readonly currentRound = computed(() => this.rounds().find(r => r.number === this.roundNumber()) ?? null);
  protected readonly timeline = computed(() => (this.detail()?.events ?? [])
    .filter(e => ['GOAL', 'OWN_GOAL', 'YELLOW_CARD', 'RED_CARD', 'PENALTY_SAVE', 'PENALTY_MISSED', 'SUBSTITUTION', 'SHOT_POST']
      .includes(e.type)));
  protected readonly topScores = computed(() => [...(this.detail()?.playerScores ?? [])]
    .sort((a, b) => Number(b.points) - Number(a.points)));

  ngOnInit(): void {
    this.api.championship().subscribe(c => {
      this.championship.set(c);
      this.roundNumber.set(c.currentRound);
    });
    this.api.standings().subscribe(s => this.standings.set(s));
    this.api.rounds().subscribe(r => this.rounds.set(r));
  }

  protected go(delta: number): void {
    const total = this.championship()?.totalRounds ?? 38;
    this.roundNumber.set(Math.min(total, Math.max(1, this.roundNumber() + delta)));
  }

  protected zone(position: number, total: number): string {
    if (position <= 4) {
      return 'top';
    }
    if (position > total - 4) {
      return 'bottom';
    }
    return '';
  }

  protected open(match: Match): void {
    this.api.match(match.id).subscribe({
      next: d => {
        this.detail.set(d);
        this.detailOpen.set(true);
      },
      error: err => this.notify.error(err)
    });
  }

  protected side(detail: MatchDetail, clubId: number): 'home' | 'away' {
    return detail.match.home.id === clubId ? 'home' : 'away';
  }
}
