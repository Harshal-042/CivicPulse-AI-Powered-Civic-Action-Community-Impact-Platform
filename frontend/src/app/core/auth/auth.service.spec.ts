import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { AuthService } from './auth.service';

describe('AuthService', () => {
  let service: AuthService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    });
    service = TestBed.inject(AuthService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('stores JWT strictly in memory signals and clears on logout', () => {
    expect(service.isAuthenticated()).toBeFalse();

    service.login('citizen@civicpulse.demo', 'CivicPulse2026!').subscribe();
    const req = httpMock.expectOne('/api/auth/login');
    expect(req.request.method).toBe('POST');
    req.flush({
      token: 'jwt.sample.token',
      user: {
        id: 1,
        email: 'citizen@civicpulse.demo',
        fullName: 'Aarav Deshmukh',
        role: 'CITIZEN',
        departmentId: null,
        organizationId: null,
      },
    });

    expect(service.isAuthenticated()).toBeTrue();
    expect(service.getToken()).toBe('jwt.sample.token');
    expect(service.role()).toBe('CITIZEN');
    expect(localStorage.getItem('token')).toBeNull();

    service.clearSession();
    expect(service.isAuthenticated()).toBeFalse();
    expect(service.getToken()).toBeNull();
  });
});
