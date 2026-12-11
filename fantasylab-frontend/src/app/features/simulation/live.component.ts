import { Component, DestroyRef, OnInit, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { ButtonModule } from 'primeng/button';
import { ProgressBarModule } from 'primeng/progressbar';
import { SkeletonModule } from 'primeng/skeleton';
import { ApiService } from '../../core/api.service';
import { AuthService } from '../../core/auth.service';
import { I18nService, NumberPipe, TranslatePipe } from '../../core/i18n/i18n.service';
import { LiveState, Match, MatchEvent, Ranking } from '../../core/models';
import { SseService } from '../../core/sse.service';
import { StatusStore } from '../../core/status.store';
import { AvatarComponent } from '../../shared/avatar.component';
import { CrestComponent } from '../../shared/crest.component';
import { EmptyStateComponent, PointsComponent, PositionBadgeComponent } from '../../shared/ui.components';

export interface FeedItem {
  event: MatchEvent;
  assist: string | null;
  match: Match | undefined;
}

const MAX_FEED = 80;

const EVENT_ICONS: Record<string, string> = {
  GOAL: 'pi pi-bullseye',
  OWN_GOAL: 'pi pi-replay',
  YELLOW_CARD: 'pi pi-stop',
  RED_CARD: 'pi pi-stop',
  GOALKEEPER_SAVE: 'pi pi-shield',
  PENALTY_SAVE: 'pi pi-shield',
  PENALTY_MISSED: 'pi pi-times-circle',
  SHOT_POST: 'pi pi-minus',
  SUBSTITUTION: 'pi pi-sync',
  ASSIST: 'pi pi-send'
};

@Component({
  selector: 'fl-live',
  imports: [
    RouterLink, ButtonModule, ProgressBarModule, SkeletonModule, TranslatePipe, NumberPipe, AvatarComponent,
    CrestComponent, PositionBadgeComponent, PointsComponent, EmptyStateComponent
  ],
  templateUrl: './live.component.html',
  styleUrl: './live.component.scss'
})
export class LiveComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly auth = inject(AuthService);
  private readonly destroyRef = inject(DestroyRef);
  protected readonly sse = inject(SseService);
  protected readonly status = inject(StatusStore);
  protected readonly i18n = inject(I18nService);

  protected readonly state = signal<LiveState | null>(null);
  protected readonly feed = signal<MatchEvent[]>([]);
  protected readonly flashed = signal<Set<number>>(new Set());
  protected readonly focusMatch = signal<number | null>(null);

  protected readonly running = computed(() => this.state()?.roundStatus === 'IN_PROGRESS');
  protected readonly totalGoals = computed(() =>
    (this.state()?.matches ?? []).reduce((sum, m) => sum + m.homeScore + m.awayScore, 0));
  protected readonly liveMatches = computed(() => (this.state()?.matches ?? []).filter(m => m.status === 'LIVE').length);

  protected readonly feedItems = computed<FeedItem[]>(() => {
    const events = this.feed();
    const matches = new Map((this.state()?.matches ?? []).map(m => [m.id, m]));
    const focus = this.focusMatch();
    const assists = events.filter(e => e.type === 'ASSIST');
    return events
      .filter(e => e.type !== 'ASSIST')
      .filter(e => focus === null || e.matchId === focus)
      .map(event => ({
        event,
        match: matches.get(event.matchId),
        assist: event.type === 'GOAL'
          ? assists.find(a => a.matchId === event.matchId && a.relatedPlayerId === event.playerId
            && a.minute === event.minute)?.playerName ?? null
          : null
      }));
  });

  protected readonly myRanking = computed(() => this.state()?.ranking?.rows.find(r => r.me) ?? null);

  ngOnInit(): void {
    this.load();
    const live$ = <T>(...types: string[]) => this.sse.on<T>(...types).pipe(takeUntilDestroyed(this.destroyRef));

    live$<{ minute: number; progress: number }>('ROUND_PROGRESS').subscribe(e => this.patch(s => ({
      ...s, minute: e.payload.minute, progress: e.payload.progress, status: 'RUNNING', roundStatus: 'IN_PROGRESS'
    })));
    live$<Match>('MATCH_STARTED', 'MATCH_SCORE_UPDATED', 'MATCH_FINISHED').subscribe(e => this.updateMatch(e.payload));
    live$<MatchEvent>('MATCH_EVENT').subscribe(e => this.addEvent(e.payload));
    live$<{ points: number; players: { playerId: number; points: number }[] }>('TEAM_SCORE_UPDATED').subscribe(e => {
      const byId = new Map(e.payload.players.map(p => [p.playerId, Number(p.points)]));
      this.patch(s => ({
        ...s,
        myTeamPoints: Number(e.payload.points),
        myPlayers: s.myPlayers.map(lp => byId.has(lp.player.id) ? { ...lp, livePoints: byId.get(lp.player.id) ?? 0 } : lp)
      }));
    });
    live$<Ranking>('RANKING_UPDATED').subscribe(e => this.patch(s => ({ ...s, ranking: this.markMe(e.payload) })));
    live$('ROUND_STARTED', 'ROUND_FINISHED', 'SIMULATION_INTERRUPTED').subscribe(() => this.load());
    this.sse.reconnected$.pipe(takeUntilDestroyed(this.destroyRef)).subscribe(() => this.load());
  }

  /** (Re)loads the full state from the API: used on entry, on round boundaries and after reconnecting. */
  protected load(): void {
    this.api.liveState().subscribe({
      next: state => {
        this.state.set({ ...state, ranking: state.ranking ? this.markMe(state.ranking) : null });
        this.feed.set([...state.feed].sort((a, b) => b.minute - a.minute || b.sequence - a.sequence).slice(0, MAX_FEED));
      },
      error: () => undefined
    });
  }

  protected icon(type: string): string {
    return EVENT_ICONS[type] ?? 'pi pi-circle';
  }

  protected toggleFocus(match: Match): void {
    this.focusMatch.set(this.focusMatch() === match.id ? null : match.id);
  }

  private patch(change: (state: LiveState) => LiveState): void {
    const current = this.state();
    if (current) {
      this.state.set(change(current));
    }
  }

  private updateMatch(match: Match): void {
    this.patch(s => {
      if (s.roundNumber !== match.roundNumber) {
        return s;
      }
      const previous = s.matches.find(m => m.id === match.id);
      if (previous && previous.homeScore + previous.awayScore !== match.homeScore + match.awayScore) {
        this.flash(match.id);
      }
      return { ...s, matches: s.matches.map(m => m.id === match.id ? match : m) };
    });
  }

  private addEvent(event: MatchEvent): void {
    const current = this.feed();
    if (current.some(e => e.matchId === event.matchId && e.sequence === event.sequence)) {
      return;
    }
    this.feed.set([event, ...current].sort((a, b) => b.minute - a.minute || b.sequence - a.sequence).slice(0, MAX_FEED));
  }

  private flash(matchId: number): void {
    this.flashed.set(new Set([...this.flashed(), matchId]));
    setTimeout(() => {
      const next = new Set(this.flashed());
      next.delete(matchId);
      this.flashed.set(next);
    }, 1600);
  }

  private markMe(ranking: Ranking): Ranking {
    const teamId = this.auth.user()?.teamId;
    return { ...ranking, rows: ranking.rows.map(r => ({ ...r, me: r.me || r.teamId === teamId })) };
  }
}
