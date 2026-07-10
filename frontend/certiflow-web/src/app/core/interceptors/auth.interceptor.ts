import { Injectable } from '@angular/core';
import {
  HttpInterceptor,
  HttpRequest,
  HttpHandler,
  HttpEvent,
} from '@angular/common/http';
import { Observable } from 'rxjs';
import { AuthService } from '../services/auth.service';

@Injectable()
export class AuthInterceptor implements HttpInterceptor {
  constructor(private authService: AuthService) {}

  intercept(
    request: HttpRequest<unknown>,
    next: HttpHandler
  ): Observable<HttpEvent<unknown>> {
    const token = this.authService.getToken();

    if (token) {
      const correlationId = this.generateCorrelationId();

      request = request.clone({
        setHeaders: {
          Authorization: `Bearer ${token}`,
          'X-Correlation-Id': correlationId,
        },
      });
    }

    return next.handle(request);
  }

  private generateCorrelationId(): string {
    return 'cf-' + Date.now().toString(36) + '-' + Math.random().toString(36).substring(2, 10);
  }
}
