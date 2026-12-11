import { HttpErrorResponse } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { MessageService } from 'primeng/api';
import { I18nService, TranslateParams } from './i18n/i18n.service';
import { ProblemDetail } from './models';

/** Toast helpers and translation of RFC 9457 Problem Details into friendly messages. */
@Injectable({ providedIn: 'root' })
export class NotifyService {
  private readonly messages = inject(MessageService);
  private readonly i18n = inject(I18nService);

  success(key: string, params?: TranslateParams): void {
    this.messages.add({ severity: 'success', summary: this.i18n.t(key, params), life: 3500 });
  }

  info(key: string, params?: TranslateParams): void {
    this.messages.add({ severity: 'info', summary: this.i18n.t(key, params), life: 4000 });
  }

  warn(key: string, params?: TranslateParams): void {
    this.messages.add({ severity: 'warn', summary: this.i18n.t(key, params), life: 5000 });
  }

  error(error: unknown): void {
    this.messages.add({ severity: 'error', summary: this.describe(error), life: 5000 });
  }

  describe(error: unknown): string {
    if (error instanceof HttpErrorResponse) {
      if (error.status === 0) {
        return this.i18n.t('errors.network');
      }
      const problem = error.error as ProblemDetail | null;
      if (problem?.code && this.i18n.has(`errors.${problem.code}`)) {
        const fields = problem.errors ? Object.values(problem.errors).join(' · ') : '';
        const base = this.i18n.t(`errors.${problem.code}`);
        return fields ? `${base} ${fields}` : base;
      }
      if (problem?.detail) {
        return problem.detail;
      }
    }
    return this.i18n.t('errors.generic');
  }
}
