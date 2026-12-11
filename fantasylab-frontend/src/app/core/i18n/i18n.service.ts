import { Injectable, Pipe, PipeTransform, computed, inject, signal } from '@angular/core';
import { EN } from './en';
import { PT_BR } from './pt-br';

export type Language = 'pt-BR' | 'en';

const STORAGE_KEY = 'fantasylab.language';
const DICTIONARIES: Record<Language, Record<string, string>> = { 'pt-BR': PT_BR, en: EN };

export type TranslateParams = Record<string, string | number | null | undefined>;

/** Lightweight runtime i18n based on signals: switching language re-renders without reloading. */
@Injectable({ providedIn: 'root' })
export class I18nService {
  readonly language = signal<Language>(this.initial());
  readonly locale = computed(() => this.language() === 'pt-BR' ? 'pt-BR' : 'en-US');
  readonly languages: { code: Language; label: string }[] = [
    { code: 'pt-BR', label: 'Português (BR)' },
    { code: 'en', label: 'English' }
  ];

  setLanguage(language: Language): void {
    this.language.set(language);
    localStorage.setItem(STORAGE_KEY, language);
    document.documentElement.lang = language;
  }

  t(key: string, params?: TranslateParams): string {
    const dictionary = DICTIONARIES[this.language()];
    let text = dictionary[key] ?? PT_BR[key] ?? key;
    if (params) {
      Object.entries(params).forEach(([name, value]) => {
        text = text.split(`{${name}}`).join(value === null || value === undefined ? '' : String(value));
      });
    }
    return text;
  }

  has(key: string): boolean {
    return key in DICTIONARIES[this.language()];
  }

  number(value: number | null | undefined, digits = 2): string {
    const safe = value ?? 0;
    return new Intl.NumberFormat(this.locale(), {
      minimumFractionDigits: digits,
      maximumFractionDigits: digits
    }).format(Number(safe));
  }

  money(value: number | null | undefined): string {
    return `FC$ ${this.number(value, 2)}`;
  }

  dateTime(value: string | null | undefined): string {
    if (!value) {
      return '—';
    }
    return new Intl.DateTimeFormat(this.locale(), { dateStyle: 'short', timeStyle: 'medium' })
      .format(new Date(value));
  }

  private initial(): Language {
    const stored = localStorage.getItem(STORAGE_KEY);
    if (stored === 'pt-BR' || stored === 'en') {
      return stored;
    }
    return navigator.language?.toLowerCase().startsWith('pt') ? 'pt-BR' : 'en';
  }
}

/** `{{ 'key' | t }}` or `{{ 'key' | t: { n: 3 } }}`. Impure so it follows the language signal. */
@Pipe({ name: 't', pure: false })
export class TranslatePipe implements PipeTransform {
  private readonly i18n = inject(I18nService);

  transform(key: string, params?: TranslateParams): string {
    return this.i18n.t(key, params);
  }
}

/** Formats a value as FantasyLab currency: `FC$ 12,34`. */
@Pipe({ name: 'money', pure: false })
export class MoneyPipe implements PipeTransform {
  private readonly i18n = inject(I18nService);

  transform(value: number | null | undefined): string {
    return this.i18n.money(value);
  }
}

/** Formats points or numbers with the current locale. */
@Pipe({ name: 'num', pure: false })
export class NumberPipe implements PipeTransform {
  private readonly i18n = inject(I18nService);

  transform(value: number | null | undefined, digits = 2): string {
    return this.i18n.number(value, digits);
  }
}

/** Formats an ISO instant as a short local date-time. */
@Pipe({ name: 'when', pure: false })
export class WhenPipe implements PipeTransform {
  private readonly i18n = inject(I18nService);

  transform(value: string | null | undefined): string {
    return this.i18n.dateTime(value);
  }
}
