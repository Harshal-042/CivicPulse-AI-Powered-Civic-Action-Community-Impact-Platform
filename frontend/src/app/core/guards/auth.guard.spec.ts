import { TestBed } from '@angular/core/testing';
import { ActivatedRouteSnapshot, RouterStateSnapshot, UrlTree, provideRouter } from '@angular/router';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { authGuard, roleGuard } from './auth.guard';
import { AuthService } from '../auth/auth.service';

describe('authGuard & roleGuard', () => {
  let authService: AuthService;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    });
    authService = TestBed.inject(AuthService);
  });

  it('redirects unauthenticated users to /login', () => {
    const result = TestBed.runInInjectionContext(() =>
      authGuard({} as ActivatedRouteSnapshot, { url: '/app/admin' } as RouterStateSnapshot)
    );
    expect(result instanceof UrlTree).toBeTrue();
    expect((result as UrlTree).toString()).toContain('/login');
  });

  it('blocks unauthorized role and allows matching role', () => {
    spyOn(authService, 'isAuthenticated').and.returnValue(true);
    const roleSpy = spyOn(authService, 'hasAnyRole').and.returnValue(false);

    const guardFn = roleGuard(['ADMIN']);
    const denied = TestBed.runInInjectionContext(() =>
      guardFn({} as ActivatedRouteSnapshot, { url: '/app/admin' } as RouterStateSnapshot)
    );
    expect(denied instanceof UrlTree).toBeTrue();
    expect((denied as UrlTree).toString()).toBe('/app/dashboard');

    roleSpy.and.returnValue(true);
    const allowed = TestBed.runInInjectionContext(() =>
      guardFn({} as ActivatedRouteSnapshot, { url: '/app/admin' } as RouterStateSnapshot)
    );
    expect(allowed).toBeTrue();
  });
});
