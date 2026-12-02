import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, throwError } from 'rxjs';
import { environment } from '../../../environments/environment';
import { AuthService } from '../services/auth.service';

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthService);
  const isExternal = /^https?:\/\//i.test(req.url);
  let request = req;

  if (!isExternal) {
    const path = req.url.startsWith('/') ? req.url : `/${req.url}`;
    request = req.clone({ url: `${environment.apiUrl}${path}` });
  }

  const token = auth.getToken();

  // Only send the token to our own API, never to third-party URLs.
  if (token && !isExternal) {
    request = request.clone({ setHeaders: { Authorization: `Bearer ${token}` } });
  }

  return next(request).pipe(
    catchError((error: HttpErrorResponse) => {
      if (error.status === 401) {
        auth.logout();
      }

      console.error(`HTTP ${error.status} ${request.method} ${request.url}`, error.message);

      return throwError(() => error);
    })
  );
};
