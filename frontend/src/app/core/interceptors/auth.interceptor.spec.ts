import { TestBed } from '@angular/core/testing';
import { HttpClient, HttpErrorResponse, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { authInterceptor, extractApiErrorMessage } from './auth.interceptor';

describe('authInterceptor & extractApiErrorMessage', () => {
  let http: HttpClient;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
        provideRouter([]),
      ],
    });
    http = TestBed.inject(HttpClient);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('normalizes HTML <!doctype SyntaxError responses into a readable string message', () => {
    let caught: HttpErrorResponse | undefined;
    http.post('/api/auth/login', { email: 'citizen@civicpulse.demo', password: 'CivicPulse2026!' }).subscribe({
      error: (err: HttpErrorResponse) => {
        caught = err;
      },
    });

    const req = httpMock.expectOne('/api/auth/login');
    req.flush('<!doctype html><html><body>Starting Server...</body></html>', {
      status: 502,
      statusText: 'Bad Gateway',
    });

    expect(caught).toBeDefined();
    expect(caught?.status).toBe(503);
    expect(typeof caught?.error?.error).toBe('string');
    expect(caught?.error?.error).toContain('port 8080');
  });

  it('never returns a SyntaxError object from extractApiErrorMessage', () => {
    const htmlErr = new HttpErrorResponse({
      status: 200,
      error: {
        error: new SyntaxError('Unexpected token \'<\''),
        text: '<!doctype html><html></html>',
      },
    });
    const msg = extractApiErrorMessage(htmlErr, 'Fallback message');
    expect(msg).toBe('Fallback message');
  });
});
