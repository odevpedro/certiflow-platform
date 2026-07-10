import { Injectable } from '@angular/core';
import {
  HttpInterceptor,
  HttpRequest,
  HttpHandler,
  HttpEvent,
  HttpErrorResponse,
} from '@angular/common/http';
import { Observable, throwError } from 'rxjs';
import { catchError } from 'rxjs/operators';
import { Router } from '@angular/router';
import { NotificationService } from '../services/notification.service';
import { AuthService } from '../services/auth.service';

@Injectable()
export class ErrorInterceptor implements HttpInterceptor {
  constructor(
    private authService: AuthService,
    private notificationService: NotificationService,
    private router: Router
  ) {}

  intercept(
    request: HttpRequest<unknown>,
    next: HttpHandler
  ): Observable<HttpEvent<unknown>> {
    return next.handle(request).pipe(
      catchError((error: HttpErrorResponse) => {
        if (error.status === 401) {
          this.authService.logout();
          this.notificationService.error('Session expired. Please login again.');
          this.router.navigate(['/login']);
        } else if (error.status === 403) {
          this.notificationService.error(
            'You do not have permission to perform this action.'
          );
        } else if (error.status >= 500) {
          this.notificationService.error(
            'Server error occurred. Please try again later.'
          );
        } else if (error.status >= 400) {
          const message =
            error.error?.message || error.error?.error || 'An error occurred.';
          this.notificationService.error(message);
        }

        return throwError(() => error);
      })
    );
  }
}
