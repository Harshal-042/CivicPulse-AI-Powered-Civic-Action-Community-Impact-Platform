import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';
import { AuthService } from '../auth/auth.service';

export function extractApiErrorMessage(err: unknown, fallback: string): string {
  if (err instanceof HttpErrorResponse) {
    const body = err.error;
    if (typeof body === 'string') {
      return body.trimStart().startsWith('<') ? fallback : body || fallback;
    }
    if (body && typeof body === 'object') {
      const inner = (body as { error?: unknown; message?: unknown }).error;
      if (typeof inner === 'string' && inner.trim().length > 0) {
        return inner;
      }
      const msg = (body as { message?: unknown }).message;
      if (typeof msg === 'string' && msg.trim().length > 0) {
        return msg;
      }
    }
  }
  return fallback;
}

function isHtmlParsingFailure(err: HttpErrorResponse): boolean {
  const body = err.error;
  if (!body) return false;
  if (typeof body === 'string' && body.trimStart().startsWith('<')) return true;
  if (typeof body === 'object') {
    const maybe = body as { error?: unknown; text?: unknown };
    if (maybe.error instanceof SyntaxError) return true;
    if (typeof maybe.text === 'string' && maybe.text.trimStart().startsWith('<')) return true;
  }
  return false;
}

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const authService = inject(AuthService);
  const router = inject(Router);
  const token = authService.getToken();

  const authReq =
    token && req.url.startsWith('/api')
      ? req.clone({
          setHeaders: {
            Authorization: `Bearer ${token}`,
          },
        })
      : req;

  return next(authReq).pipe(
    catchError((err: HttpErrorResponse) => {
      if (err.status === 401 && authService.isAuthenticated() && !req.url.includes('/api/auth/login')) {
        authService.clearSession();
        void router.navigate(['/login'], { queryParams: { expired: '1' } });
      }

      if (req.url.startsWith('/api') && isHtmlParsingFailure(err)) {
        const offlineMsg =
          'Spring Boot backend API is not running on port 8080 (received HTML instead of JSON). Start PostgreSQL and Spring Boot locally to use live authentication and data.';
        return throwError(
          () =>
            new HttpErrorResponse({
              error: { error: offlineMsg },
              headers: err.headers,
              status: 503,
              statusText: 'Service Unavailable',
              url: err.url ?? undefined,
            })
        );
      }

      return throwError(() => err);
    })
  );
};
