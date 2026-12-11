import { Component, DestroyRef, OnInit, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { ButtonModule } from 'primeng/button';
import { SelectButtonModule } from 'primeng/selectbutton';
import { SkeletonModule } from 'primeng/skeleton';
import { TooltipModule } from 'primeng/tooltip';
import { ApiService } from '../../core/api.service';
import { I18nService, MoneyPipe, NumberPipe, TranslatePipe } from '../../core/i18n/i18n.service';
import { Formation, Lineup, LineupPlayer, POSITIONS, Position } from '../../core/models';
import { NotifyService } from '../../core/notify.service';
import { SseService } from '../../core/sse.service';
import { AvatarComponent } from '../../shared/avatar.component';
import { toPitchPlayers } from '../../shared/charts';
import { CrestComponent } from '../../shared/crest.component';
import { PitchComponent, PitchPlayer } from '../../shared/pitch.component';
import {
  EmptyStateComponent, PlayerStatusComponent, PointsComponent, PositionBadgeComponent
} from '../../shared/ui.components';

@Component({
  selector: 'fl-lineup',
  imports: [
    FormsModule, RouterLink, ButtonModule, SelectButtonModule, SkeletonModule, TooltipModule, TranslatePipe, MoneyPipe,
    NumberPipe, AvatarComponent, CrestComponent, PitchComponent, PositionBadgeComponent, PlayerStatusComponent,
    PointsComponent, EmptyStateComponent
  ],
  templateUrl: './lineup.component.html',
  styleUrl: './lineup.component.scss'
})
export class LineupComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly notify = inject(NotifyService);
  private readonly sse = inject(SseService);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);
  protected readonly i18n = inject(I18nService);

  protected readonly lineup = signal<Lineup | null>(null);
  protected readonly formations = signal<Formation[]>([]);
  protected readonly selectedId = signal<number | null>(null);
  protected readonly busy = signal(false);

  protected readonly editable = computed(() => this.lineup()?.marketOpen ?? false);
  protected readonly live = computed(() => this.lineup()?.roundStatus === 'IN_PROGRESS');

  protected readonly pitchPlayers = computed<PitchPlayer[]>(() => {
    const lineup = this.lineup();
    return lineup ? toPitchPlayers(this.ordered(lineup), this.live()) : [];
  });

  /** Players that do not fit the chosen formation (after a formation change). */
  protected readonly excess = computed<LineupPlayer[]>(() => {
    const lineup = this.lineup();
    if (!lineup) {
      return [];
    }
    return POSITIONS.flatMap(position => this.ordered(lineup)
      .filter(lp => lp.player.position === position)
      .slice(lineup.slots[position] ?? 0));
  });

  protected readonly selected = computed(() =>
    this.lineup()?.players.find(lp => lp.player.id === this.selectedId()) ?? null);

  protected readonly missing = computed(() => {
    const lineup = this.lineup();
    if (!lineup) {
      return 0;
    }
    const fitting = lineup.players.length - this.excess().length;
    return Math.max(0, 11 - fitting);
  });

  protected readonly formationOptions = computed(() => this.formations().map(f => ({ label: f.label, value: f.label })));

  protected readonly grouped = computed(() => {
    const lineup = this.lineup();
    if (!lineup) {
      return [];
    }
    return POSITIONS.map(position => ({
      position,
      players: lineup.players.filter(lp => lp.player.position === position)
    })).filter(group => group.players.length > 0);
  });

  ngOnInit(): void {
    this.api.formations().subscribe(f => this.formations.set(f));
    this.load();
    this.sse.on('MARKET_STATUS_CHANGED', 'ROUND_FINISHED', 'ROUND_STARTED')
      .pipe(takeUntilDestroyed(this.destroyRef)).subscribe(() => this.load());
    this.sse.on<{ players: { playerId: number; points: number }[] }>('TEAM_SCORE_UPDATED')
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(event => this.applyLivePoints(event.payload.players));
  }

  protected load(): void {
    this.api.lineup().subscribe({ next: l => this.lineup.set(l), error: err => this.notify.error(err) });
  }

  protected issueText(issue: string): string {
    const [code, position, count] = issue.split(':');
    if (position) {
      return this.i18n.t(`lineup.issue.${code}`, { pos: this.i18n.t(`position.${position}`), n: count });
    }
    return this.i18n.t(`lineup.issue.${code}`);
  }

  protected changeFormation(label: string | null): void {
    const current = this.lineup();
    if (!label || !current || label === current.formation) {
      return;
    }
    this.run(this.api.changeFormation(label), () => this.notify.info('lineup.formationChanged', { f: label }));
  }

  protected select(player: PitchPlayer): void {
    this.selectedId.set(this.selectedId() === player.id ? null : player.id);
  }

  protected makeCaptain(lp: LineupPlayer): void {
    this.run(this.api.chooseCaptain(lp.player.id), () => this.notify.success('lineup.captainSet', { name: lp.player.name }));
  }

  protected sell(lp: LineupPlayer): void {
    this.run(this.api.sell(lp.player.id), () => {
      this.selectedId.set(null);
      this.notify.success('market.sold', { name: lp.player.name, price: this.i18n.number(lp.player.price) });
    });
  }

  protected confirm(): void {
    this.run(this.api.confirmLineup(), l => this.notify.success('lineup.confirmed', { n: l.roundNumber }));
  }

  protected draft(): void {
    this.run(this.api.saveDraft(), () => this.notify.success('lineup.draftSaved'));
  }

  protected hire(position: Position): void {
    void this.router.navigate(['/market'], { queryParams: { position } });
  }

  private run(request: ReturnType<ApiService['lineup']>, done: (lineup: Lineup) => void): void {
    this.busy.set(true);
    request.subscribe({
      next: lineup => {
        this.lineup.set(lineup);
        this.busy.set(false);
        done(lineup);
      },
      error: err => {
        this.busy.set(false);
        this.notify.error(err);
      }
    });
  }

  /** Captain first is irrelevant on the pitch; keep a stable order by price within each position. */
  private ordered(lineup: Lineup): LineupPlayer[] {
    return [...lineup.players].sort((a, b) => Number(b.player.price) - Number(a.player.price) || a.player.id - b.player.id);
  }

  private applyLivePoints(points: { playerId: number; points: number }[]): void {
    const current = this.lineup();
    if (!current) {
      return;
    }
    const byId = new Map(points.map(p => [p.playerId, Number(p.points)]));
    this.lineup.set({
      ...current,
      players: current.players.map(lp => byId.has(lp.player.id) ? { ...lp, livePoints: byId.get(lp.player.id) ?? 0 } : lp)
    });
  }
}
