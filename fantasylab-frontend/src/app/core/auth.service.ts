import { Injectable, computed, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { Observable, tap } from 'rxjs';
import { ApiService } from './api.service';
import { AuthResponse, CurrentUser } from './models';

const STORAGE_KEY = 'fantasylab.session';

interface StoredSession {
  token: string;
  expiresAt: number;
  user: CurrentUser;
}

/** Holds the authenticated session as signals. The JWT is only ever sent in the Authorization header. */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly api = inject(ApiService);
  private readonly router = inject(Router);
  private readonly session = signal<StoredSession | null>(this.restore());

  readonly user = computed(() => this.session()?.user ?? null);
  readonly isAuthenticated = computed(() => this.session() !== null);
  readonly isAdmin = computed(() => this.session()?.user.role === 'ADMIN');

  token(): string | null {
    const current = this.session();
    if (!current) {
      return null;
    }
    if (Date.now() >= current.expiresAt) {
      this.clear();
      return null;
    }
    return current.token;
  }

  login(username: string, password: string): Observable<AuthResponse> {
    return this.api.login(username, password).pipe(tap(response => {
      const stored: StoredSession = {
        token: response.token,
        expiresAt: Date.now() + response.expiresIn * 1000,
        user: response.user
      };
      localStorage.setItem(STORAGE_KEY, JSON.stringify(stored));
      this.session.set(stored);
    }));
  }

  updateUser(user: CurrentUser): void {
    const current = this.session();
    if (current) {
      const updated = { ...current, user };
      localStorage.setItem(STORAGE_KEY, JSON.stringify(updated));
      this.session.set(updated);
    }
  }

  logout(): void {
    this.clear();
    void this.router.navigate(['/login']);
  }

  /** Called when the API answers 401: the session is no longer valid. */
  expire(): void {
    if (this.session()) {
      this.clear();
      void this.router.navigate(['/login'], { queryParams: { expired: 1 } });
    }
  }

  private clear(): void {
    localStorage.removeItem(STORAGE_KEY);
    this.session.set(null);
  }

  private restore(): StoredSession | null {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      if (!raw) {
        return null;
      }
      const parsed = JSON.parse(raw) as StoredSession;
      if (!parsed.token || Date.now() >= parsed.expiresAt) {
        localStorage.removeItem(STORAGE_KEY);
        return null;
      }
      return parsed;
    } catch {
      return null;
    }
  }
}
