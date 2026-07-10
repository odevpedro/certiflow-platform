import { Component, OnInit, OnDestroy } from '@angular/core';
import { Subject } from 'rxjs';
import { takeUntil, finalize } from 'rxjs/operators';
import { ApiService } from '../core/services/api.service';
import { Tenant, Subscription, Usage, Plan } from '../core/models/tenant.model';

@Component({
  selector: 'app-plan',
  templateUrl: './plan.component.html',
  styles: [
    `
      .plan-container { max-width: 800px; margin: 0 auto; }
      .loading-shade { display: flex; justify-content: center; padding: 80px 0; }
      .plan-header { text-align: center; padding: 16px 0; }
      .plan-name { font-size: 24px; font-weight: 500; margin: 0; }
      .plan-price { font-size: 36px; font-weight: 700; color: #3f51b5; margin: 8px 0; }
      .plan-price span { font-size: 16px; font-weight: 400; color: rgba(0,0,0,0.54); }
      .plan-status { margin: 8px 0; }
      .usage-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 16px; }
      .usage-item { }
      .usage-header { display: flex; justify-content: space-between; margin-bottom: 4px; }
      .usage-label { font-size: 13px; color: rgba(0,0,0,0.54); }
      .usage-value { font-size: 13px; font-weight: 500; }
      .usage-limit { font-size: 11px; color: rgba(0,0,0,0.4); margin-top: 2px; }
      .feature-list { padding: 0; }
      .feature-item { display: flex; align-items: center; gap: 8px; padding: 8px 0; }
      .feature-item mat-icon { color: #4caf50; font-size: 20px; width: 20px; height: 20px; }
      .subscription-info { display: flex; flex-direction: column; gap: 4px; }
      .subscription-info .label { font-size: 12px; color: rgba(0,0,0,0.54); }
      .subscription-info .value { font-size: 14px; font-weight: 500; }
      @media (max-width: 599px) {
        .usage-grid { grid-template-columns: 1fr; }
      }
    `,
  ],
})
export class PlanComponent implements OnInit, OnDestroy {
  tenant: Tenant | null = null;
  isLoading = true;

  private destroy$ = new Subject<void>();

  constructor(private apiService: ApiService) {}

  ngOnInit(): void {
    this.loadPlan();
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
  }

  loadPlan(): void {
    this.isLoading = true;
    this.apiService
      .get<Tenant>('/tenants/current')
      .pipe(
        takeUntil(this.destroy$),
        finalize(() => (this.isLoading = false))
      )
      .subscribe({
        next: (data) => {
          this.tenant = data;
        },
      });
  }

  getUsagePercent(used: number, limit: number): number {
    if (limit === 0) return 100;
    return Math.min(100, Math.round((used / limit) * 100));
  }

  getUsageColor(used: number, limit: number): string {
    const pct = this.getUsagePercent(used, limit);
    if (pct >= 90) return 'warn';
    if (pct >= 70) return 'accent';
    return 'primary';
  }
}
