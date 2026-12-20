import { Component, OnInit, OnDestroy, ViewChild } from '@angular/core';
import { MatSidenav } from '@angular/material/sidenav';
import { Router } from '@angular/router';
import { BreakpointObserver, Breakpoints } from '@angular/cdk/layout';
import { Subject } from 'rxjs';
import { takeUntil } from 'rxjs/operators';
import { AuthService } from './core/services/auth.service';

interface NavItem {
  label: string;
  route: string;
  icon: string;
  permission?: string;
}

@Component({
  selector: 'app-root',
  templateUrl: './app.component.html',
  styleUrls: ['./app.component.scss'],
})
export class AppComponent implements OnInit, OnDestroy {
  @ViewChild('sidenav') sidenav!: MatSidenav;

  isAuthenticated = false;
  isMobile = false;
  currentUser: any = null;
  isLoading = false;

  navItems: NavItem[] = [
    { label: 'Dashboard', route: '/dashboard', icon: 'dashboard' },
    { label: 'Suppliers', route: '/suppliers', icon: 'business', permission: 'suppliers:read' },
    { label: 'Categories', route: '/categories', icon: 'category', permission: 'categories:read' },
    { label: 'Documents', route: '/documents', icon: 'description', permission: 'documents:read' },
    { label: 'Reviews', route: '/reviews', icon: 'rate_review', permission: 'reviews:read' },
    { label: 'Audit Log', route: '/audit', icon: 'security', permission: 'audit:read' },
    { label: 'Users', route: '/users', icon: 'people', permission: 'users:read' },
    { label: 'Settings', route: '/settings', icon: 'settings' },
    { label: 'Plan', route: '/plan', icon: 'subscriptions' },
  ];

  private destroy$ = new Subject<void>();

  constructor(
    private authService: AuthService,
    public readonly router: Router,
    private breakpointObserver: BreakpointObserver
  ) {}

  ngOnInit(): void {
    this.isAuthenticated = this.authService.isAuthenticated();

    this.breakpointObserver
      .observe([Breakpoints.Handset, Breakpoints.TabletPortrait])
      .pipe(takeUntil(this.destroy$))
      .subscribe((result) => {
        this.isMobile = result.matches;
        if (this.isMobile && this.sidenav) {
          this.sidenav.close();
        }
      });

    if (this.isAuthenticated) {
      this.loadUser();
    }

    this.authService.currentUser$
      .pipe(takeUntil(this.destroy$))
      .subscribe((user) => {
        this.currentUser = user;
      });
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
  }

  loadUser(): void {
    this.authService.getCurrentUser().subscribe({
      next: (user) => {
        this.currentUser = user;
      },
    });
  }

  logout(): void {
    this.authService.logout();
    this.isAuthenticated = false;
    this.currentUser = null;
    this.router.navigate(['/login']);
  }

  toggleSidenav(): void {
    this.sidenav.toggle();
  }

  hasPermission(permission?: string): boolean {
    if (!permission) return true;
    if (!this.currentUser?.permissions) return false;
    return this.currentUser.permissions.includes(permission);
  }

  navigateTo(route: string): void {
    this.router.navigate([route]);
    if (this.isMobile) {
      this.sidenav.close();
    }
  }
}
