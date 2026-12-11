import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { ButtonModule } from 'primeng/button';
import { InputTextModule } from 'primeng/inputtext';
import { PasswordModule } from 'primeng/password';
import { AuthService } from '../../core/auth.service';
import { I18nService, TranslatePipe } from '../../core/i18n/i18n.service';
import { NotifyService } from '../../core/notify.service';
import { ThemeService } from '../../core/theme.service';
import { LogoComponent } from '../../shared/logo.component';

interface DemoAccount {
  label: string;
  icon: string;
  username: string;
  password: string;
}

@Component({
  selector: 'fl-login',
  imports: [ReactiveFormsModule, ButtonModule, InputTextModule, PasswordModule, TranslatePipe, LogoComponent],
  templateUrl: './login.component.html',
  styleUrl: './login.component.scss'
})
export class LoginComponent {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly notify = inject(NotifyService);
  protected readonly i18n = inject(I18nService);
  protected readonly theme = inject(ThemeService);

  protected readonly loading = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly expired = inject(ActivatedRoute).snapshot.queryParamMap.has('expired');

  /** Demonstration-only credentials, seeded by the backend. */
  protected readonly demoAccounts: DemoAccount[] = [
    { label: 'login.demoPlayer', icon: 'pi pi-user', username: 'demo', password: 'demo123' },
    { label: 'login.demoAdmin', icon: 'pi pi-shield', username: 'admin', password: 'admin123' },
    { label: 'login.demoOther', icon: 'pi pi-users', username: 'maria', password: 'fantasy123' }
  ];

  protected readonly form = inject(FormBuilder).nonNullable.group({
    username: ['', [Validators.required, Validators.maxLength(60)]],
    password: ['', [Validators.required, Validators.maxLength(100)]]
  });

  protected fill(account: DemoAccount): void {
    this.form.setValue({ username: account.username, password: account.password });
    this.error.set(null);
  }

  protected submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.loading.set(true);
    this.error.set(null);
    const { username, password } = this.form.getRawValue();
    this.auth.login(username.trim(), password).subscribe({
      next: () => void this.router.navigate(['/dashboard']),
      error: err => {
        this.loading.set(false);
        this.error.set(this.notify.describe(err));
      }
    });
  }

  protected toggleLanguage(): void {
    this.i18n.setLanguage(this.i18n.language() === 'pt-BR' ? 'en' : 'pt-BR');
  }
}
