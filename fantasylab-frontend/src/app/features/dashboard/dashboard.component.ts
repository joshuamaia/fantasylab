import { Component, DestroyRef, OnInit, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Router, RouterLink } from '@angular/router';
import { ButtonModule } from 'primeng/button';
import { ChartModule } from 'primeng/chart';
import { SkeletonModule } from 'primeng/skeleton';
import { ApiService } from '../../core/api.service';
import { I18nService, MoneyPipe, NumberPipe, TranslatePipe } from '../../core/i18n/i18n.service';
import { Dashboard, Player } from '../../core/models';
import { SseService } from '../../core/sse.service';
import { ThemeService } from '../../core/theme.service';
import { AvatarComponent } from '../../shared/avatar.component';
import { barDataset, baseChartOptions, lineDataset, toPitchPlayers } from '../../shared/charts';
import { CrestComponent } from '../../shared/crest.component';
import { PitchComponent } from '../../shared/pitch.component';
import {
  EmptyStateComponent, PointsComponent, PositionBadgeComponent, StatCardComponent, VariationComponent
} from '../../shared/ui.components';

@Component({
  selector: 'fl-dashboard',
  imports: [
    RouterLink, ButtonModule, ChartModule, SkeletonModule, TranslatePipe, MoneyPipe, NumberPipe, AvatarComponent,
    CrestComponent, PitchComponent, StatCardComponent, VariationComponent, PositionBadgeComponent, PointsComponent,
    EmptyStateComponent
  ],
  templateUrl: './dashboard.component.html',
  styleUrl: './dashboard.component.scss'
})
export class DashboardComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly sse = inject(SseService);
  private readonly theme = inject(ThemeService);
  private readonly destroyRef = inject(DestroyRef);
  private readonly router = inject(Router);
  protected readonly i18n = inject(I18nService);

  protected readonly data = signal<Dashboard | null>(null);
  protected readonly failed = signal(false);

  protected readonly pitchPlayers = computed(() => {
    const lineup = this.data()?.lineup;
    return lineup ? toPitchPlayers(lineup.players, lineup.roundStatus === 'IN_PROGRESS') : [];
  });

  protected readonly patrimonyChart = computed(() => {
    const d = this.data();
    this.i18n.language();
    return {
      labels: (d?.patrimonyEvolution ?? []).map(p => this.label(p.roundNumber)),
      datasets: [lineDataset(this.i18n.t('common.patrimony'), (d?.patrimonyEvolution ?? []).map(p => Number(p.value)))]
    };
  });

  protected readonly scoreChart = computed(() => {
    const d = this.data();
    this.i18n.language();
    return {
      labels: (d?.scoreEvolution ?? []).map(p => this.label(p.roundNumber)),
      datasets: [barDataset(this.i18n.t('common.points'), (d?.scoreEvolution ?? []).map(p => Number(p.value)))]
    };
  });

  protected readonly lineOptions = computed(() => {
    this.theme.theme();
    return baseChartOptions();
  });

  protected readonly barOptions = computed(() => {
    this.theme.theme();
    return baseChartOptions({ suggestedMin: 0 });
  });

  ngOnInit(): void {
    this.load();
    this.sse.on('ROUND_FINISHED', 'MARKET_STATUS_CHANGED', 'ROUND_STARTED')
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(() => this.load());
  }

  protected load(): void {
    this.failed.set(false);
    this.api.dashboard().subscribe({
      next: d => this.data.set(d),
      error: () => this.failed.set(true)
    });
  }

  protected openPlayer(player: Player): void {
    void this.router.navigate(['/players', player.id]);
  }

  private label(round: number): string {
    return round === 0 ? '—' : `R${round}`;
  }
}
