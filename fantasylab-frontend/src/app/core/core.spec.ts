import { HttpClient, HttpErrorResponse, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { MessageService } from 'primeng/api';
import { authInterceptor } from './auth.interceptor';
import { AuthService } from './auth.service';
import { adminGuard, authGuard } from './guards';
import { I18nService } from './i18n/i18n.service';
import { AuthResponse } from './models';
import { NotifyService } from './notify.service';
import { SseService } from './sse.service';

const RESPONSE: AuthResponse = {
  token: 'header.payload.signature',
  tokenType: 'Bearer',
  expiresIn: 3600,
  user: { id: 2, username: 'demo', displayName: 'Diego Demonstração', role: 'PLAYER', teamId: 2, teamName: 'Demolidores FC' }
};

describe('Core services', () => {
  let http: HttpTestingController;

  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
        MessageService
      ]
    });
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    http.verify();
    localStorage.clear();
  });

  function signIn(role: 'PLAYER' | 'ADMIN' = 'PLAYER'): AuthService {
    const auth = TestBed.inject(AuthService);
    auth.login('demo', 'demo123').subscribe();
    http.expectOne('/api/auth/login').flush({ ...RESPONSE, user: { ...RESPONSE.user, role } });
    return auth;
  }

  describe('AuthService', () => {
    it('stores the session and exposes it through signals', () => {
      const auth = signIn();
      expect(auth.isAuthenticated()).toBeTrue();
      expect(auth.user()?.username).toBe('demo');
      expect(auth.isAdmin()).toBeFalse();
      expect(auth.token()).toBe(RESPONSE.token);
    });

    it('does not send the token on the login request itself', () => {
      TestBed.inject(AuthService).login('demo', 'demo123').subscribe();
      const request = http.expectOne('/api/auth/login');
      expect(request.request.headers.has('Authorization')).toBeFalse();
      request.flush(RESPONSE);
    });

    it('clears the session on logout', () => {
      const auth = signIn();
      auth.logout();
      expect(auth.isAuthenticated()).toBeFalse();
      expect(auth.token()).toBeNull();
    });
  });

  describe('authInterceptor', () => {
    it('adds the bearer token as a header, never in the URL', () => {
      signIn();
      TestBed.inject(HttpClient).get('/api/dashboard').subscribe();
      const request = http.expectOne('/api/dashboard');
      expect(request.request.headers.get('Authorization')).toBe(`Bearer ${RESPONSE.token}`);
      expect(request.request.urlWithParams).not.toContain(RESPONSE.token);
      request.flush({});
    });

    it('ends the session when the API answers 401', () => {
      const auth = signIn();
      TestBed.inject(HttpClient).get('/api/dashboard').subscribe({ error: () => undefined });
      http.expectOne('/api/dashboard').flush({}, { status: 401, statusText: 'Unauthorized' });
      expect(auth.isAuthenticated()).toBeFalse();
    });
  });

  describe('guards', () => {
    it('redirects anonymous users to the login page', () => {
      const result = TestBed.runInInjectionContext(() => authGuard({} as never, {} as never));
      expect(TestBed.inject(Router).serializeUrl(result as never)).toBe('/login');
    });

    it('keeps players out of the administration area', () => {
      signIn('PLAYER');
      const result = TestBed.runInInjectionContext(() => adminGuard({} as never, {} as never));
      expect(TestBed.inject(Router).serializeUrl(result as never)).toBe('/dashboard');
    });

    it('lets administrators in', () => {
      signIn('ADMIN');
      expect(TestBed.runInInjectionContext(() => adminGuard({} as never, {} as never))).toBeTrue();
    });
  });

  describe('I18nService', () => {
    it('translates with parameters and switches language', () => {
      const i18n = TestBed.inject(I18nService);
      i18n.setLanguage('pt-BR');
      expect(i18n.t('common.roundN', { n: 4 })).toBe('Rodada 4');
      expect(i18n.money(12.5)).toBe('FC$ 12,50');
      i18n.setLanguage('en');
      expect(i18n.t('common.roundN', { n: 4 })).toBe('Round 4');
      expect(i18n.money(12.5)).toBe('FC$ 12.50');
    });

    it('falls back to the key when a translation is missing', () => {
      expect(TestBed.inject(I18nService).t('does.not.exist')).toBe('does.not.exist');
    });
  });

  describe('NotifyService', () => {
    it('translates Problem Detail codes into friendly messages', () => {
      const i18n = TestBed.inject(I18nService);
      i18n.setLanguage('en');
      const error = new HttpErrorResponse({ status: 422, error: { status: 422, code: 'INSUFFICIENT_BALANCE' } });
      expect(TestBed.inject(NotifyService).describe(error)).toBe('Not enough balance for this purchase.');
    });

    it('reports network failures', () => {
      TestBed.inject(I18nService).setLanguage('en');
      const error = new HttpErrorResponse({ status: 0 });
      expect(TestBed.inject(NotifyService).describe(error)).toBe('Could not reach the server.');
    });
  });

  describe('SseService.parse', () => {
    it('parses id, event and multi-line data', () => {
      const sse = TestBed.inject(SseService);
      const parsed = sse.parse('id: 42\nevent: MATCH_EVENT\ndata: {"a":\ndata: 1}');
      expect(parsed).toEqual({ id: '42', event: 'MATCH_EVENT', data: '{"a":\n1}' });
    });

    it('ignores heartbeat comments', () => {
      expect(TestBed.inject(SseService).parse(': heartbeat 2026-01-01T00:00:00Z')).toBeNull();
    });
  });
});
