import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideNoopAnimations } from '@angular/platform-browser/animations';
import { provideRouter, Router } from '@angular/router';
import { MessageService } from 'primeng/api';
import { providePrimeNG } from 'primeng/config';
import { I18nService } from '../../core/i18n/i18n.service';
import { LoginComponent } from './login.component';

describe('LoginComponent', () => {
  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({
      imports: [LoginComponent],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting(), provideNoopAnimations(),
        providePrimeNG(), MessageService]
    });
    TestBed.inject(I18nService).setLanguage('en');
  });

  afterEach(() => localStorage.clear());

  it('fills the form from a demo account button and signs in', () => {
    const fixture = TestBed.createComponent(LoginComponent);
    fixture.detectChanges();
    const element = fixture.nativeElement as HTMLElement;
    const navigate = spyOn(TestBed.inject(Router), 'navigate').and.resolveTo(true);

    element.querySelector<HTMLButtonElement>('[data-user=admin]')!.click();
    fixture.detectChanges();
    expect((element.querySelector('#username') as HTMLInputElement).value).toBe('admin');

    element.querySelector<HTMLButtonElement>('button[type=submit]')!.click();
    const http = TestBed.inject(HttpTestingController);
    const request = http.expectOne('/api/auth/login');
    expect(request.request.body).toEqual({ username: 'admin', password: 'admin123' });
    request.flush({ token: 't', tokenType: 'Bearer', expiresIn: 60,
      user: { id: 1, username: 'admin', displayName: 'Ana', role: 'ADMIN', teamId: 1, teamName: 'Lab' } });
    expect(navigate).toHaveBeenCalledWith(['/dashboard']);
  });

  it('shows the translated error for invalid credentials', () => {
    const fixture = TestBed.createComponent(LoginComponent);
    fixture.detectChanges();
    const element = fixture.nativeElement as HTMLElement;
    element.querySelector<HTMLButtonElement>('[data-user=demo]')!.click();
    element.querySelector<HTMLButtonElement>('button[type=submit]')!.click();
    TestBed.inject(HttpTestingController).expectOne('/api/auth/login')
      .flush({ status: 401, code: 'INVALID_CREDENTIALS' }, { status: 401, statusText: 'Unauthorized' });
    fixture.detectChanges();
    expect(element.querySelector('[role=alert]')?.textContent).toContain('Invalid username or password.');
  });
});
