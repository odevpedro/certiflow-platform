import { Component, OnInit, OnDestroy } from '@angular/core';
import { Subject } from 'rxjs';
import { takeUntil, finalize } from 'rxjs/operators';
import { Router } from '@angular/router';
import { ApiService } from '../../core/services/api.service';

@Component({
  selector: 'app-supplier-dashboard',
  templateUrl: './supplier-dashboard.component.html',
  styles: [
    `
      .loading-shade { display: flex; justify-content: center; padding: 80px 0; }
      .stat-cards { display: grid; grid-template-columns: repeat(auto-fill, minmax(200px, 1fr)); gap: 16px; margin-bottom: 24px; }
      .stat-card { text-align: center; padding: 20px; }
      .stat-icon { font-size: 36px; width: 36px; height: 36px; margin-bottom: 8px; }
      .stat-value { font-size: 28px; font-weight: 500; }
      .stat-label { font-size: 12px; color: rgba(0,0,0,0.54); text-transform: uppercase; letter-spacing: 0.5px; }
      .status-item { display: flex; align-items: center; gap: 12px; padding: 12px 0; border-bottom: 1px solid rgba(0,0,0,0.06); }
      .status-item:last-child { border-bottom: none; }
      .status-doc-name { flex: 1; font-size: 14px; }
      .quick-actions { display: flex; gap: 12px; flex-wrap: wrap; }
      @media (max-width: 599px) {
        .stat-cards { grid-template-columns: 1fr 1fr; }
      }
    `,
  ],
})
export class SupplierDashboardComponent implements OnInit, OnDestroy {
  summary: any = null;
  isLoading = true;

  private destroy$ = new Subject<void>();

  constructor(
    private apiService: ApiService,
    private router: Router
  ) {}

  ngOnInit(): void {
    this.loadDashboard();
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
  }

  loadDashboard(): void {
    this.isLoading = true;
    this.apiService
      .get<any>('/supplier-portal/dashboard')
      .pipe(
        takeUntil(this.destroy$),
        finalize(() => (this.isLoading = false))
      )
      .subscribe({
        next: (data) => {
          this.summary = data;
        },
        error: () => {
          this.summary = {
            totalDocuments: 0,
            approvedDocuments: 0,
            pendingDocuments: 0,
            rejectedDocuments: 0,
            complianceScore: 0,
            pendingRequirements: [],
          };
        },
      });
  }

  goToDocuments(): void {
    this.router.navigate(['/portal/documents']);
  }
}
