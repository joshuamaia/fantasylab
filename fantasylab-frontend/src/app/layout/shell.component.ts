import { LowerCasePipe } from '@angular/common';
import { Component, DestroyRef, OnDestroy, OnInit, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { NavigationEnd, Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { filter } from 'rxjs';
import { ButtonModule } from 'primeng/button';
import { TooltipModule } from 'primeng/tooltip';
import { AuthService } from '../core/auth.service';
import { I18nService, Language, TranslatePipe } from '../core/i18n/i18n.service';
import { NotifyService } from '../core/notify.service';
import { SseService } from '../core/sse.service';
import { StatusStore } from '../core/status.store';
import { ThemeService } from '../core/theme.service';
import { LogoComponent } from '../shared/logo.component';

interface NavItem {
  path: string;
  icon: string;
  label: string;
  admin?: boolean;
}

interface NavSection {
  label: string;
  items: NavItem[];
}

@Component({
  selector: 'fl-shell',
  imports: [RouterOutlet, RouterLink, RouterLinkActive, LowerCasePipe, ButtonModule, TooltipModule, TranslatePipe, LogoComponent],
  templateUrl: './shell.component.html',
  styleUrl: './shell.component.scss'
})
export class ShellComponent implements OnInit, OnDestroy {
  protected readonly auth = inject(AuthService);
  protected readonly i18n = inject(I18nService);
  protected readonly theme = inject(ThemeService);
  protected readonly status = inject(StatusStore);
  protected readonly sse = inject(SseService);
  private readonly notify = inject(NotifyService);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);

  protected readonly menuOpen = signal(false);
  protected readonly initials = computed(() => (this.auth.user()?.displayName ?? '?')
    .split(' ').map(part => part[0]).slice(0, 2).join('').toUpperCase());

  protected readonly sections: NavSection[] = [
    {
      label: 'nav.section.play',
      items: [
        { path: '/dashboard', icon: 'pi pi-th-large', label: 'nav.dashboard' },
        { path: '/market', icon: 'pi pi-shopping-cart', label: 'nav.market' },
        { path: '/lineup', icon: 'pi pi-sitemap', label: 'nav.lineup' }
      ]
    },
    {
      label: 'nav.section.follow',
      items: [
        { path: '/live', icon: 'pi pi-bolt', label: 'nav.live' },
        { path: '/championship', icon: 'pi pi-calendar', label: 'nav.championship' },
        { path: '/ranking', icon: 'pi pi-trophy', label: 'nav.ranking' },
        { path: '/history', icon: 'pi pi-history', label: 'nav.history' }
      ]
    },
    {
      label: 'nav.section.manage',
      items: [
        { path: '/rules', icon: 'pi pi-book', label: 'nav.rules' },
        { path: '/admin', icon: 'pi pi-shield', label: 'nav.admin', admin: true }
      ]
    }
  ];

  ngOnInit(): void {
    this.sse.connect();
    this.status.start();
    this.sse.on<{ roundNumber: number }>('ROUND_STARTED').pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(event => this.notify.info('live.started', { n: event.payload.roundNumber }));
    this.sse.on<{ roundNumber: number }>('ROUND_FINISHED').pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(event => this.notify.success('live.finished', { n: event.payload.roundNumber }));
    this.sse.on('SIMULATION_INTERRUPTED').pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(() => this.notify.warn('live.interrupted'));
    this.router.events.pipe(filter(e => e instanceof NavigationEnd), takeUntilDestroyed(this.destroyRef))
      .subscribe(() => this.menuOpen.set(false));
  }

  ngOnDestroy(): void {
    this.sse.disconnect();
    this.status.stop();
  }

  protected visible(items: NavItem[]): NavItem[] {
    return items.filter(item => !item.admin || this.auth.isAdmin());
  }

  protected switchLanguage(): void {
    const next: Language = this.i18n.language() === 'pt-BR' ? 'en' : 'pt-BR';
    this.i18n.setLanguage(next);
  }

  protected logout(): void {
    this.sse.disconnect();
    this.auth.logout();
  }
}
