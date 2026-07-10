import { ComponentFixture, TestBed, fakeAsync, tick } from '@angular/core/testing';
import { HttpClientTestingModule } from '@angular/common/http/testing';
import { RouterTestingModule } from '@angular/router/testing';
import { BrowserAnimationsModule } from '@angular/platform-browser/animations';
import { MatCardModule } from '@angular/material/card';
import { MatGridListModule } from '@angular/material/grid-list';
import { MatIconModule } from '@angular/material/icon';
import { MatButtonModule } from '@angular/material/button';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatListModule } from '@angular/material/list';
import { MatChipsModule } from '@angular/material/chips';
import { MatDividerModule } from '@angular/material/divider';
import { MatTooltipModule } from '@angular/material/tooltip';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { of } from 'rxjs';

import { DashboardComponent } from './dashboard.component';
import { ApiService } from '../core/services/api.service';
import { SharedModule } from '../shared/shared.module';

describe('DashboardComponent', () => {
  let component: DashboardComponent;
  let fixture: ComponentFixture<DashboardComponent>;
  let apiServiceMock: jasmine.SpyObj<ApiService>;

  const mockSummary = {
    totalSuppliers: 50,
    compliantSuppliers: 35,
    warningSuppliers: 10,
    blockedSuppliers: 5,
    pendingDocuments: 12,
    expiringDocuments: 8,
    expiredDocuments: 3,
    pendingReviews: 7,
    overdueReviews: 2,
    quotaUsage: 0.65,
    periodStart: '2024-01-01',
    periodEnd: '2024-12-31',
  };

  const mockComplianceData = [
    { category: 'Food Services', compliant: 15, nonCompliant: 5, total: 20, complianceRate: 75 },
    { category: 'Logistics', compliant: 10, nonCompliant: 2, total: 12, complianceRate: 83 },
  ];

  const mockExpirationData = [
    { month: '2024-01', expiring: 3, expired: 1 },
    { month: '2024-02', expiring: 5, expired: 2 },
  ];

  const mockReviewPerformance = [
    { reviewer: 'John Doe', completed: 20, approved: 18, rejected: 2, averageTime: 24 },
  ];

  const mockRecentActivity = [
    {
      id: '1',
      action: 'Document Uploaded',
      description: 'License uploaded for Supplier XYZ',
      actorName: 'John Doe',
      resourceType: 'DOCUMENT',
      resourceName: 'Business License',
      createdAt: '2024-01-15T10:30:00Z',
    },
  ];

  beforeEach(async () => {
    apiServiceMock = jasmine.createSpyObj('ApiService', ['get']);
    apiServiceMock.get.and.callFake((path: string) => {
      switch (path) {
        case '/dashboard/summary':
          return of(mockSummary);
        case '/dashboard/compliance-by-category':
          return of(mockComplianceData);
        case '/dashboard/expiration-trend':
          return of(mockExpirationData);
        case '/dashboard/review-performance':
          return of(mockReviewPerformance);
        case '/dashboard/recent-activity':
          return of(mockRecentActivity);
        default:
          return of([]);
      }
    });

    await TestBed.configureTestingModule({
      declarations: [DashboardComponent],
      imports: [
        HttpClientTestingModule,
        RouterTestingModule,
        BrowserAnimationsModule,
        SharedModule,
        MatCardModule,
        MatGridListModule,
        MatIconModule,
        MatButtonModule,
        MatProgressBarModule,
        MatListModule,
        MatChipsModule,
        MatDividerModule,
        MatTooltipModule,
        MatProgressSpinnerModule,
      ],
      providers: [{ provide: ApiService, useValue: apiServiceMock }],
    }).compileComponents();

    fixture = TestBed.createComponent(DashboardComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('should load dashboard data on init', fakeAsync(() => {
    expect(apiServiceMock.get).toHaveBeenCalledWith('/dashboard/summary', undefined);
    expect(apiServiceMock.get).toHaveBeenCalledWith('/dashboard/compliance-by-category');
    expect(apiServiceMock.get).toHaveBeenCalledWith('/dashboard/expiration-trend');
    expect(apiServiceMock.get).toHaveBeenCalledWith('/dashboard/review-performance');
    expect(apiServiceMock.get).toHaveBeenCalledWith('/dashboard/recent-activity', undefined);
  }));

  it('should populate summary data', fakeAsync(() => {
    expect(component.summary).toEqual(mockSummary);
    expect(component.summary?.totalSuppliers).toBe(50);
    expect(component.summary?.compliantSuppliers).toBe(35);
  }));

  it('should populate compliance data', () => {
    expect(component.complianceData.length).toBe(2);
    expect(component.complianceData[0].category).toBe('Food Services');
  });

  it('should populate review performance', () => {
    expect(component.reviewPerformance.length).toBe(1);
    expect(component.reviewPerformance[0].reviewer).toBe('John Doe');
  });

  it('should populate recent activities', () => {
    expect(component.recentActivities.length).toBe(1);
    expect(component.recentActivities[0].action).toBe('Document Uploaded');
  });

  it('should calculate quota percentage', () => {
    const percent = component.getQuotaPercent();
    expect(percent).toBe(65);
  });

  it('should return correct quota color based on percentage', () => {
    expect(component.getQuotaColor()).toBe('accent');
  });

  it('should handle error state gracefully', fakeAsync(() => {
    apiServiceMock.get.and.returnValue(of(null));
    component.loadDashboard();
    tick();
    expect(component.error).toBeFalse();
  }));

  it('should cleanup subscriptions on destroy', () => {
    const nextSpy = spyOn(component['destroy$'], 'next');
    const completeSpy = spyOn(component['destroy$'], 'complete');

    component.ngOnDestroy();

    expect(nextSpy).toHaveBeenCalled();
    expect(completeSpy).toHaveBeenCalled();
  });
});
