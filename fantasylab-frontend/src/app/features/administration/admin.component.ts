import { Component, DestroyRef, OnInit, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ButtonModule } from 'primeng/button';
import { InputTextModule } from 'primeng/inputtext';
import { ProgressBarModule } from 'primeng/progressbar';
import { SelectButtonModule } from 'primeng/selectbutton';
import { SkeletonModule } from 'primeng/skeleton';
import { TableModule } from 'primeng/table';
import { ApiService } from '../../core/api.service';
import { AuthService } from '../../core/auth.service';
import { I18nService, TranslatePipe, WhenPipe } from '../../core/i18n/i18n.service';
import { AdminOverview, Execution, SimulationError, SimulationSpeed } from '../../core/models';
import { NotifyService } from '../../core/notify.service';
import { SseService } from '../../core/sse.service';
import { StatusStore } from '../../core/status.store';
import { EmptyStateComponent, StatCardComponent } from '../../shared/ui.components';

@Component({
  selector: 'fl-admin',
  imports: [
    FormsModule, RouterLink, ButtonModule, InputTextModule, ProgressBarModule, SelectButtonModule, SkeletonModule,
    TableModule, TranslatePipe, WhenPipe, StatCardComponent, EmptyStateComponent
  ],
  templateUrl: './admin.component.html',
  styleUrl: './admin.component.scss'
})
export class AdminComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly notify = inject(NotifyService);
  private readonly sse = inject(SseService);
  private readonly auth = inject(AuthService);
  private readonly destroyRef = inject(DestroyRef);
  protected readonly status = inject(StatusStore);
  protected readonly i18n = inject(I18nService);

  protected readonly overview = signal<AdminOverview | null>(null);
  protected readonly errors = signal<SimulationError[]>([]);
  protected readonly speed = signal<SimulationSpeed>('FAST');
  protected readonly busy = signal(false);
  protected readonly confirmation = signal('');

  protected readonly speedOptions = computed(() => {
    this.i18n.language();
    return (this.overview()?.speeds ?? []).filter(s => s.speed !== 'INSTANT').map(s => ({
      label: `${this.i18n.t('admin.speed.' + s.speed)} (${this.i18n.t('admin.speedHint', { s: s.approximateSeconds })})`,
      value: s.speed
    }));
  });

  protected readonly active = computed(() => this.overview()?.activeExecution ?? null);
  protected readonly finished = computed(() => {
    const c = this.overview()?.championship;
    return !!c && c.finishedRounds >= c.totalRounds;
  });

  ngOnInit(): void {
    this.load();
    this.sse.on('ROUND_STARTED', 'ROUND_FINISHED', 'SIMULATION_INTERRUPTED', 'MARKET_STATUS_CHANGED')
      .pipe(takeUntilDestroyed(this.destroyRef)).subscribe(() => this.load());
    this.sse.on<{ minute: number; progress: number }>('ROUND_PROGRESS').pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(event => {
        const current = this.overview();
        if (current?.activeExecution) {
          this.overview.set({
            ...current,
            activeExecution: { ...current.activeExecution, minute: event.payload.minute, progress: event.payload.progress }
          });
        }
      });
  }

  protected load(): void {
    this.api.adminOverview().subscribe({ next: o => this.overview.set(o), error: err => this.notify.error(err) });
    this.api.simulationErrors().subscribe({ next: e => this.errors.set(e), error: () => undefined });
  }

  protected start(): void {
    this.busy.set(true);
    this.api.startSimulation(this.speed()).subscribe({
      next: execution => {
        this.busy.set(false);
        this.notify.success('admin.started', { n: execution.roundNumber });
        this.status.refresh();
        this.load();
      },
      error: err => {
        this.busy.set(false);
        this.notify.error(err);
      }
    });
  }

  protected resume(execution: Execution): void {
    this.busy.set(true);
    this.api.resumeSimulation(execution.id, this.speed()).subscribe({
      next: () => {
        this.busy.set(false);
        this.notify.success('admin.resumed');
        this.status.refresh();
        this.load();
      },
      error: err => {
        this.busy.set(false);
        this.notify.error(err);
      }
    });
  }

  protected market(open: boolean): void {
    this.busy.set(true);
    (open ? this.api.openMarket() : this.api.closeMarket()).subscribe({
      next: () => {
        this.busy.set(false);
        this.notify.success(open ? 'admin.marketOpened' : 'admin.marketClosed');
        this.status.refresh();
        this.load();
      },
      error: err => {
        this.busy.set(false);
        this.notify.error(err);
      }
    });
  }

  protected reset(): void {
    this.busy.set(true);
    this.api.reset(this.confirmation()).subscribe({
      next: () => {
        this.busy.set(false);
        this.notify.success('admin.resetDone');
        this.auth.logout();
      },
      error: err => {
        this.busy.set(false);
        this.notify.error(err);
      }
    });
  }

  protected resumable(execution: Execution): boolean {
    return execution.status === 'INTERRUPTED' || execution.status === 'FAILED';
  }
}
