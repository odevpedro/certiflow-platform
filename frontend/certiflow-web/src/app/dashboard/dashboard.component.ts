import { Component, OnInit, OnDestroy } from '@angular/core';
import { Subject } from 'rxjs';
import { takeUntil, finalize } from 'rxjs/operators';
import { ApiService } from '../core/services/api.service';
import {
  DashboardSummary,
  ComplianceData,
  ExpirationData,
  ReviewPerformance,
  RecentActivity,
} from '../core/models/dashboard.model';

@Component({
  selector: 'app-dashboard',
  templateUrl: './dashboard.component.html',
  styleUrls: ['./dashboard.component.scss'],
})
export class DashboardComponent implements OnInit, OnDestroy {
  summary: DashboardSummary | null = null;
  complianceData: ComplianceData[] = [];
  expirationData: ExpirationData[] = [];
  reviewPerformance: ReviewPerformance[] = [];
  recentActivities: RecentActivity[] = [];
  isLoading = true;
  error = false;

  private destroy$ = new Subject<void>();

  constructor(private apiService: ApiService) {}

  ngOnInit(): void {
    this.loadDashboard();
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
  }

  loadDashboard(): void {
    this.isLoading = true;
    this.error = false;

    this.apiService
      .get<DashboardSummary>('/dashboard/summary')
      .pipe(
        takeUntil(this.destroy$),
        finalize(() => (this.isLoading = false))
      )
      .subscribe({
        next: (data) => {
          this.summary = data;
        },
        error: () => {
          this.error = true;
        },
      });

    this.apiService
      .get<ComplianceData[]>('/dashboard/compliance-by-category')
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: (data) => (this.complianceData = data),
      });

    this.apiService
      .get<ExpirationData[]>('/dashboard/expiration-trend')
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: (data) => (this.expirationData = data),
      });

    this.apiService
      .get<ReviewPerformance[]>('/dashboard/review-performance')
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: (data) => (this.reviewPerformance = data),
      });

    this.apiService
      .get<RecentActivity[]>('/dashboard/recent-activity', undefined)
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: (data) => (this.recentActivities = data),
      });
  }

  getQuotaPercent(): number {
    if (!this.summary) return 0;
    return Math.min(100, Math.round(this.summary.quotaUsage * 100));
  }

  getQuotaColor(): string {
    const pct = this.getQuotaPercent();
    if (pct >= 90) return 'warn';
    if (pct >= 70) return 'accent';
    return 'primary';
  }
}
