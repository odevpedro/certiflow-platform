import { TestBed, fakeAsync, tick } from '@angular/core/testing';
import { HttpClientTestingModule, HttpTestingController } from '@angular/common/http/testing';
import { RouterTestingModule } from '@angular/router/testing';
import { Router } from '@angular/router';
import { AuthService } from './auth.service';
import { environment } from '../../../environments/environment';

describe('AuthService', () => {
  let service: AuthService;
  let httpMock: HttpTestingController;
  let router: Router;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [HttpClientTestingModule, RouterTestingModule],
      providers: [AuthService],
    });

    service = TestBed.inject(AuthService);
    httpMock = TestBed.inject(HttpTestingController);
    router = TestBed.inject(Router);

    localStorage.clear();
  });

  afterEach(() => {
    httpMock.verify();
    localStorage.clear();
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });

  it('should login and store token', fakeAsync(() => {
    const mockResponse = {
      token: 'test-jwt-token',
      user: {
        id: '1',
        email: 'test@example.com',
        name: 'Test User',
        role: 'ADMIN',
        permissions: ['all'],
        tenantId: 'tenant-1',
        active: true,
        createdAt: '2024-01-01T00:00:00Z',
        updatedAt: '2024-01-01T00:00:00Z',
      },
    };

    service.login('test@example.com', 'password123').subscribe((response) => {
      expect(response.token).toBe('test-jwt-token');
      expect(response.user.email).toBe('test@example.com');
    });

    const req = httpMock.expectOne(`${environment.apiUrl}/auth/login`);
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({
      email: 'test@example.com',
      password: 'password123',
    });
    req.flush(mockResponse);

    expect(localStorage.getItem(environment.authTokenKey)).toBe('test-jwt-token');
  }));

  it('should logout and clear token', fakeAsync(() => {
    localStorage.setItem(environment.authTokenKey, 'test-token');
    const navigateSpy = spyOn(router, 'navigate');

    service.logout();

    expect(localStorage.getItem(environment.authTokenKey)).toBeNull();
    expect(navigateSpy).toHaveBeenCalledWith(['/login']);
  }));

  it('should return false for isAuthenticated when no token exists', () => {
    expect(service.isAuthenticated()).toBeFalse();
  });

  it('should return true for isAuthenticated when valid token exists', () => {
    const futureExp = Math.floor(Date.now() / 1000) + 3600;
    const tokenPayload = {
      sub: '1',
      exp: futureExp,
      user: {
        id: '1',
        email: 'test@example.com',
        name: 'Test',
        role: 'ADMIN',
        permissions: ['all'],
      },
    };
    const token = btoa(JSON.stringify({ alg: 'HS256', typ: 'JWT' })) + '.' +
                  btoa(JSON.stringify(tokenPayload)) + '.signature';
    localStorage.setItem(environment.authTokenKey, token);

    expect(service.isAuthenticated()).toBeTrue();
  });

  it('should fetch current user', fakeAsync(() => {
    const mockUser = {
      id: '1',
      email: 'test@example.com',
      name: 'Test User',
      role: 'ADMIN',
      permissions: ['all'],
      tenantId: 'tenant-1',
      active: true,
      createdAt: '2024-01-01T00:00:00Z',
      updatedAt: '2024-01-01T00:00:00Z',
    };

    service.getCurrentUser().subscribe((user) => {
      expect(user.email).toBe('test@example.com');
    });

    const req = httpMock.expectOne(`${environment.apiUrl}/auth/me`);
    expect(req.request.method).toBe('GET');
    req.flush(mockUser);
  }));

  it('should check permissions', () => {
    const user = {
      id: '1',
      email: 'test@example.com',
      name: 'Test',
      role: 'ADMIN',
      permissions: ['suppliers:read', 'documents:write'],
    };
    (service as any).currentUserSubject.next(user);

    expect(service.hasPermission('suppliers:read')).toBeTrue();
    expect(service.hasPermission('users:delete')).toBeFalse();
  });

  it('should check role', () => {
    const user = {
      id: '1',
      email: 'test@example.com',
      name: 'Test',
      role: 'ADMIN',
      permissions: [],
    };
    (service as any).currentUserSubject.next(user);

    expect(service.hasRole('ADMIN')).toBeTrue();
    expect(service.hasRole('REVIEWER')).toBeFalse();
  });

  it('should refresh token', fakeAsync(() => {
    const mockResponse = {
      token: 'new-jwt-token',
      user: {
        id: '1',
        email: 'test@example.com',
        name: 'Test User',
        role: 'ADMIN',
        permissions: ['all'],
        tenantId: 'tenant-1',
        active: true,
        createdAt: '2024-01-01T00:00:00Z',
        updatedAt: '2024-01-01T00:00:00Z',
      },
    };

    service.refreshToken().subscribe((response) => {
      expect(response.token).toBe('new-jwt-token');
    });

    const req = httpMock.expectOne(`${environment.apiUrl}/auth/refresh`);
    expect(req.request.method).toBe('POST');
    req.flush(mockResponse);

    expect(localStorage.getItem(environment.authTokenKey)).toBe('new-jwt-token');
  }));
});
