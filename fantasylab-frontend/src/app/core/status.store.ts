import { Injectable, computed, inject, signal } from '@angular/core';
import { ApiService } from './api.service';
import { MarketStatus } from './models';
import { SseService } from './sse.service';

/** Championship-wide status (market, current round, live progress) shared by the shell and pages. */
@Injectable({ providedIn: 'root' })
export class StatusStore {
  private readonly api = inject(ApiService);
  private readonly sse = inject(SseService);
  private started = false;

  readonly market = signal<MarketStatus | null>(null);
  readonly liveMinute = signal<number | null>(null);
  readonly liveProgress = signal<number>(0);
  readonly marketOpen = computed(() => this.market()?.marketOpen ?? false);
  readonly roundLive = computed(() => this.market()?.roundStatus === 'IN_PROGRESS');

  start(): void {
    if (this.started) {
      return;
    }
    this.started = true;
    this.refresh();
    this.sse.on('MARKET_STATUS_CHANGED', 'ROUND_STARTED', 'ROUND_FINISHED', 'SIMULATION_INTERRUPTED')
      .subscribe(() => this.refresh());
    this.sse.on<{ minute: number; progress: number }>('ROUND_PROGRESS').subscribe(event => {
      this.liveMinute.set(event.payload.minute);
      this.liveProgress.set(event.payload.progress);
      const current = this.market();
      if (current && current.roundStatus !== 'IN_PROGRESS') {
        this.refresh();
      }
    });
    this.sse.reconnected$.subscribe(() => this.refresh());
  }

  stop(): void {
    this.started = false;
    this.market.set(null);
  }

  refresh(): void {
    this.api.marketStatus().subscribe({
      next: status => {
        this.market.set(status);
        if (status.roundStatus !== 'IN_PROGRESS') {
          this.liveMinute.set(null);
          this.liveProgress.set(0);
        }
      },
      error: () => undefined
    });
  }
}
