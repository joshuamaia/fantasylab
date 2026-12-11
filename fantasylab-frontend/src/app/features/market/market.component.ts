import { Component, DestroyRef, OnInit, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { debounceTime } from 'rxjs';
import { ButtonModule } from 'primeng/button';
import { CheckboxModule } from 'primeng/checkbox';
import { DialogModule } from 'primeng/dialog';
import { InputNumberModule } from 'primeng/inputnumber';
import { InputTextModule } from 'primeng/inputtext';
import { PaginatorModule, PaginatorState } from 'primeng/paginator';
import { SelectModule } from 'primeng/select';
import { SelectButtonModule } from 'primeng/selectbutton';
import { SkeletonModule } from 'primeng/skeleton';
import { TableModule } from 'primeng/table';
import { TooltipModule } from 'primeng/tooltip';
import { ApiService } from '../../core/api.service';
import { I18nService, MoneyPipe, NumberPipe, TranslatePipe, WhenPipe } from '../../core/i18n/i18n.service';
import {
  Club, Lineup, MarketFilter, Page, Player, PlayerStatus, POSITIONS, Position, Transaction
} from '../../core/models';
import { NotifyService } from '../../core/notify.service';
import { SseService } from '../../core/sse.service';
import { AvatarComponent } from '../../shared/avatar.component';
import { CrestComponent } from '../../shared/crest.component';
import {
  EmptyStateComponent, PlayerStatusComponent, PointsComponent, PositionBadgeComponent, VariationComponent
} from '../../shared/ui.components';

const PAGE_SIZE = 15;

@Component({
  selector: 'fl-market',
  imports: [
    ReactiveFormsModule, RouterLink, ButtonModule, CheckboxModule, DialogModule, InputNumberModule, InputTextModule,
    PaginatorModule, SelectModule, SelectButtonModule, SkeletonModule, TableModule, TooltipModule, TranslatePipe,
    MoneyPipe, NumberPipe, WhenPipe, AvatarComponent, CrestComponent, PositionBadgeComponent, PlayerStatusComponent,
    VariationComponent, PointsComponent, EmptyStateComponent
  ],
  templateUrl: './market.component.html',
  styleUrl: './market.component.scss'
})
export class MarketComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly notify = inject(NotifyService);
  private readonly sse = inject(SseService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);
  protected readonly i18n = inject(I18nService);

  protected readonly page = signal<Page<Player> | null>(null);
  protected readonly loading = signal(true);
  protected readonly lineup = signal<Lineup | null>(null);
  protected readonly clubs = signal<Club[]>([]);
  protected readonly busy = signal<number | null>(null);
  protected readonly transactions = signal<Transaction[]>([]);
  protected readonly showTransactions = signal(false);
  protected readonly pageIndex = signal(0);

  protected readonly form = inject(FormBuilder).group({
    name: [''],
    clubId: [null as number | null],
    position: [null as Position | null],
    minPrice: [null as number | null],
    maxPrice: [null as number | null],
    minAverage: [null as number | null],
    status: [null as PlayerStatus | null],
    onlyValued: [false],
    sort: ['price'],
    direction: ['desc' as 'asc' | 'desc']
  });

  protected readonly positionOptions = computed(() => {
    this.i18n.language();
    return [{ label: this.i18n.t('common.all'), value: null as Position | null },
      ...POSITIONS.map(p => ({ label: this.i18n.t(`positionShort.${p}`), value: p as Position | null }))];
  });

  protected readonly statusOptions = computed(() => {
    this.i18n.language();
    return (['AVAILABLE', 'DOUBTFUL', 'INJURED', 'SUSPENDED'] as PlayerStatus[])
      .map(s => ({ label: this.i18n.t(`status.${s}`), value: s }));
  });

  protected readonly sortOptions = computed(() => {
    this.i18n.language();
    return ['price', 'averageScore', 'lastScore', 'totalScore', 'variation', 'name', 'age']
      .map(s => ({ label: this.i18n.t(`market.sort.${s}`), value: s }));
  });

  protected readonly filled = computed(() => {
    const lineup = this.lineup();
    const counts: Partial<Record<Position, number>> = {};
    lineup?.players.forEach(lp => counts[lp.player.position] = (counts[lp.player.position] ?? 0) + 1);
    return POSITIONS.map(position => ({
      position,
      filled: counts[position] ?? 0,
      slots: lineup?.slots[position] ?? 0
    })).filter(entry => entry.slots > 0 || entry.filled > 0);
  });

  protected readonly marketOpen = computed(() => this.lineup()?.marketOpen ?? false);

  ngOnInit(): void {
    const position = this.route.snapshot.queryParamMap.get('position') as Position | null;
    if (position && POSITIONS.includes(position)) {
      this.form.patchValue({ position }, { emitEvent: false });
    }
    this.api.clubs().subscribe(clubs => this.clubs.set(clubs));
    this.loadLineup();
    this.search();
    this.form.valueChanges.pipe(debounceTime(300), takeUntilDestroyed(this.destroyRef)).subscribe(() => {
      this.pageIndex.set(0);
      this.search();
    });
    this.sse.on('MARKET_STATUS_CHANGED', 'ROUND_FINISHED').pipe(takeUntilDestroyed(this.destroyRef)).subscribe(() => {
      this.loadLineup();
      this.search();
    });
  }

  protected search(): void {
    const value = this.form.getRawValue();
    const filter: MarketFilter = {
      name: value.name?.trim() || undefined,
      clubId: value.clubId,
      position: value.position,
      minPrice: value.minPrice,
      maxPrice: value.maxPrice,
      minAverage: value.minAverage,
      status: value.status,
      onlyValued: value.onlyValued || undefined,
      sort: value.sort ?? 'price',
      direction: value.direction ?? 'desc',
      page: this.pageIndex(),
      size: PAGE_SIZE
    };
    this.loading.set(true);
    this.api.market(filter).subscribe({
      next: page => {
        this.page.set(page);
        this.loading.set(false);
      },
      error: err => {
        this.loading.set(false);
        this.notify.error(err);
      }
    });
  }

  protected onPage(state: PaginatorState): void {
    this.pageIndex.set(state.page ?? 0);
    this.search();
  }

  protected toggleDirection(): void {
    const current = this.form.controls.direction.value;
    this.form.controls.direction.setValue(current === 'asc' ? 'desc' : 'asc');
  }

  protected clear(): void {
    this.form.reset({ name: '', sort: 'price', direction: 'desc', onlyValued: false });
  }

  protected positionFull(player: Player): boolean {
    const entry = this.filled().find(f => f.position === player.position);
    return !!entry && entry.filled >= entry.slots;
  }

  protected cannotAfford(player: Player): boolean {
    return (this.lineup()?.balance ?? 0) < player.price;
  }

  protected buy(player: Player): void {
    this.busy.set(player.id);
    this.api.buy(player.id).subscribe({
      next: lineup => {
        this.lineup.set(lineup);
        this.busy.set(null);
        this.notify.success('market.bought', { name: player.name, price: this.i18n.number(player.price) });
        this.search();
      },
      error: err => {
        this.busy.set(null);
        this.notify.error(err);
      }
    });
  }

  protected sell(player: Player): void {
    this.busy.set(player.id);
    this.api.sell(player.id).subscribe({
      next: lineup => {
        this.lineup.set(lineup);
        this.busy.set(null);
        this.notify.success('market.sold', { name: player.name, price: this.i18n.number(player.price) });
        this.search();
      },
      error: err => {
        this.busy.set(null);
        this.notify.error(err);
      }
    });
  }

  protected openTransactions(): void {
    this.api.transactions().subscribe(list => {
      this.transactions.set(list);
      this.showTransactions.set(true);
    });
  }

  protected openPlayer(player: Player): void {
    void this.router.navigate(['/players', player.id]);
  }

  private loadLineup(): void {
    this.api.lineup().subscribe({ next: lineup => this.lineup.set(lineup), error: () => undefined });
  }
}
