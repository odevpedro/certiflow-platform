import { Component, OnInit, OnDestroy } from '@angular/core';
import { Router } from '@angular/router';
import { Subject } from 'rxjs';
import { takeUntil } from 'rxjs/operators';
import { AuthService } from '../../core/services/auth.service';

@Component({
  selector: 'app-supplier-layout',
  templateUrl: './supplier-layout.component.html',
  styles: [
    `
      .portal-toolbar { position: sticky; top: 0; z-index: 1000; }
      .portal-title { font-size: 18px; font-weight: 500; margin-left: 8px; }
      .portal-sidenav-container { height: calc(100vh - 64px); }
      .portal-sidenav { width: 240px; background: #fafafa; }
      .portal-content { padding: 24px; background: #f5f5f5; min-height: 100%; }
      .nav-item { display: flex; align-items: center; gap: 12px; padding: 12px 16px; cursor: pointer; color: rgba(0,0,0,0.6); text-decoration: none; transition: all 0.2s; border-radius: 4px; margin: 2px 8px; }
      .nav-item:hover { background: rgba(0,0,0,0.04); color: rgba(0,0,0,0.87); }
      .nav-item.active { background: rgba(63,81,181,0.08); color: #3f51b5; font-weight: 500; }
      .nav-item mat-icon { font-size: 20px; width: 20px; height: 20px; }
      @media (max-width: 599px) {
        .portal-sidenav-container { height: calc(100vh - 56px); }
        .portal-content { padding: 16px; }
      }
    `,
  ],
})
export class SupplierLayoutComponent implements OnInit, OnDestroy {
  currentUser: any = null;

  private destroy$ = new Subject<void>();

  constructor(
    private authService: AuthService,
    private router: Router
  ) {}

  ngOnInit(): void {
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

  logout(): void {
    this.authService.logout();
  }
}
