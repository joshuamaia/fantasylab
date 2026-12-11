import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ButtonModule } from 'primeng/button';
import { InputNumberModule } from 'primeng/inputnumber';
import { SelectModule } from 'primeng/select';
import { SkeletonModule } from 'primeng/skeleton';
import { ApiService } from '../../core/api.service';
import { AuthService } from '../../core/auth.service';
import { I18nService, NumberPipe, TranslatePipe } from '../../core/i18n/i18n.service';
import { ScoringRule } from '../../core/models';
import { NotifyService } from '../../core/notify.service';
import { StatusStore } from '../../core/status.store';

/** Scoring table and game rules; administrators can edit the table (applies from the next round). */
@Component({
  selector: 'fl-rules',
  imports: [FormsModule, ButtonModule, InputNumberModule, SelectModule, SkeletonModule, TranslatePipe, NumberPipe],
  template: `
    <div class="page">
      <header class="page-header">
        <div>
          <h1>{{ 'rules.title' | t }}</h1>
          <p>{{ 'rules.subtitle' | t }}</p>
        </div>
        <div class="actions">
          <p-select [options]="roundOptions()" optionLabel="label" optionValue="value" [ngModel]="viewRound()"
                    (ngModelChange)="selectRound($event)" [placeholder]="'rules.viewRound' | t" />
          @if (auth.isAdmin() && viewRound() === null) {
            @if (editing()) {
              <button pButton type="button" [label]="'common.cancel' | t" severity="secondary" [outlined]="true"
                      (click)="cancel()"></button>
              <button pButton type="button" icon="pi pi-save" [label]="'common.save' | t" [loading]="saving()"
                      (click)="save()"></button>
            } @else {
              <button pButton type="button" icon="pi pi-pencil" [label]="'rules.edit' | t" [outlined]="true"
                      [disabled]="status.roundLive()" (click)="editing.set(true)"></button>
            }
          }
        </div>
      </header>

      <div class="layout">
        <section class="card">
          <div class="card-title">
            <h2><i class="pi pi-table"></i>{{ 'rules.scoring' | t }}
              @if (viewRound() !== null) { · {{ 'common.roundN' | t: { n: viewRound() } }} }</h2>
          </div>
          @if (editing()) { <p class="banner"><i class="pi pi-info-circle"></i>{{ 'rules.lockedHint' | t }}</p> }
          @if (rules().length) {
            <div class="rules">
              @for (rule of rules(); track rule.eventType) {
                <div class="rule" [class.neg]="rule.points < 0">
                  <span class="name">{{ 'event.' + rule.eventType | t }}</span>
                  @if (editing()) {
                    <p-inputnumber [(ngModel)]="rule.points" mode="decimal" [minFractionDigits]="1" [maxFractionDigits]="2"
                                   [min]="-50" [max]="50" [showButtons]="true" [step]="0.1" inputStyleClass="rule-input" />
                  } @else {
                    <span class="value">{{ rule.points > 0 ? '+' : '' }}{{ rule.points | num: 1 }}</span>
                  }
                </div>
              }
            </div>
          } @else {
            <p-skeleton height="20rem" />
          }
        </section>

        <section class="card how">
          <div class="card-title"><h2><i class="pi pi-book"></i>{{ 'rules.howTo' | t }}</h2></div>
          <ol>
            @for (key of ['rules.r1', 'rules.r2', 'rules.r3', 'rules.r4', 'rules.r5', 'rules.r6', 'rules.r7']; track key) {
              <li>{{ key | t }}</li>
            }
          </ol>
          <div class="formula">
            <span class="muted small">{{ 'common.variation' | t }}</span>
            <code>Δ = (pts − avg) × 0,20 &nbsp;|&nbsp; ±20% &nbsp;|&nbsp; ≥ FC$ 1,00</code>
          </div>
        </section>
      </div>
    </div>
  `,
  styles: [`
    .layout { display: grid; grid-template-columns: minmax(0, 1.2fr) minmax(0, 1fr); gap: 1.25rem; align-items: start; }
    .rules { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: .5rem; }
    .rule { display: flex; align-items: center; justify-content: space-between; gap: .75rem; padding: .7rem .9rem;
      border-radius: 12px; background: var(--fl-surface-2); border-left: 4px solid var(--fl-primary); }
    .rule.neg { border-left-color: var(--fl-down); }
    .name { font-weight: 600; }
    .value { font-weight: 800; font-size: 1.05rem; color: var(--fl-primary); font-variant-numeric: tabular-nums; }
    .neg .value { color: var(--fl-down); }
    :host ::ng-deep .rule-input { width: 5.5rem; text-align: right; }
    ol { margin: 0; padding-left: 1.2rem; display: flex; flex-direction: column; gap: .7rem; }
    li::marker { color: var(--fl-primary); font-weight: 800; }
    .formula { margin-top: 1.25rem; display: flex; flex-direction: column; gap: .35rem; }
    code { padding: .7rem .9rem; border-radius: 10px; background: var(--fl-surface-3); font-size: .85rem; }
    @media (max-width: 1000px) { .layout, .rules { grid-template-columns: minmax(0, 1fr); } }
  `]
})
export class RulesComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly notify = inject(NotifyService);
  private readonly i18n = inject(I18nService);
  protected readonly auth = inject(AuthService);
  protected readonly status = inject(StatusStore);

  protected readonly rules = signal<ScoringRule[]>([]);
  protected readonly editing = signal(false);
  protected readonly saving = signal(false);
  protected readonly viewRound = signal<number | null>(null);

  protected readonly roundOptions = computed(() => {
    this.i18n.language();
    const market = this.status.market();
    const played = market ? (market.roundStatus === 'FINISHED' ? market.currentRound : market.currentRound - 1) : 0;
    return [
      { label: this.i18n.t('rules.current'), value: null as number | null },
      ...Array.from({ length: Math.max(played, 0) }, (_, i) => played - i)
        .map(n => ({ label: this.i18n.t('common.roundN', { n }), value: n as number | null }))
    ];
  });

  ngOnInit(): void {
    this.load();
  }

  protected selectRound(round: number | null): void {
    this.viewRound.set(round);
    this.editing.set(false);
    this.load();
  }

  protected cancel(): void {
    this.editing.set(false);
    this.load();
  }

  protected save(): void {
    this.saving.set(true);
    const payload = this.rules().map(r => ({ eventType: r.eventType, points: Number(r.points) }));
    this.api.updateScoringRules(payload).subscribe({
      next: rules => {
        this.rules.set(rules.map(r => ({ ...r })));
        this.saving.set(false);
        this.editing.set(false);
        this.notify.success('rules.saved');
      },
      error: err => {
        this.saving.set(false);
        this.notify.error(err);
      }
    });
  }

  private load(): void {
    const round = this.viewRound();
    const request = round === null ? this.api.scoringRules() : this.api.roundScoringRules(round);
    request.subscribe({
      next: rules => this.rules.set(rules.map(r => ({ ...r, points: Number(r.points) }))),
      error: err => this.notify.error(err)
    });
  }
}
