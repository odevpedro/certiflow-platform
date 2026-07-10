import { Component, OnInit, OnDestroy, ViewChild } from '@angular/core';
import { Subject } from 'rxjs';
import { takeUntil, finalize } from 'rxjs/operators';
import { MatPaginator } from '@angular/material/paginator';
import { MatSort } from '@angular/material/sort';
import { MatTableDataSource } from '@angular/material/table';
import { FormControl, FormGroup } from '@angular/forms';
import { ApiService } from '../../core/services/api.service';
import { NotificationService } from '../../core/services/notification.service';
import { AuditEvent, AuditEventType } from '../../core/models/audit.model';
import { PagedResponse } from '../../core/models/pagination.model';

@Component({
  selector: 'app-audit-log',
  templateUrl: './audit-log.component.html',
  styles: [
    `
      .filters-row { display: flex; gap: 16px; align-items: flex-start; flex-wrap: wrap; margin-bottom: 16px; }
      .filter-field { min-width: 200px; flex: 1; }
      .filter-date { min-width: 160px; }
      .loading-shade { display: flex; justify-content: center; padding: 24px; }
      .event-details { padding: 12px; background: #f5f5f5; border-radius: 4px; margin: 8px 0; font-size: 13px; }
      .event-details pre { margin: 0; white-space: pre-wrap; font-family: 'Roboto Mono', monospace; font-size: 12px; }
      .mat-mdc-row.expanded { background: #f5f5f5; }
      .row-detail { overflow: hidden; }
      @media (max-width: 768px) {
        .filter-field, .filter-date { min-width: 100%; width: 100%; }
      }
    `,
  ],
})
export class AuditLogComponent implements OnInit, OnDestroy {
  displayedColumns: string[] = [
    'createdAt',
    'eventType',
    'actorName',
    'action',
    'resourceName',
    'actions',
  ];
  dataSource = new MatTableDataSource<AuditEvent>();
  totalElements = 0;
  pageSize = 20;
  pageIndex = 0;
  isLoading = false;
  expandedElement: AuditEvent | null = null;

  eventTypes = Object.values(AuditEventType);

  filterForm = new FormGroup({
    search: new FormControl(''),
    eventType: new FormControl(''),
    actorName: new FormControl(''),
    startDate: new FormControl(null),
    endDate: new FormControl(null),
  });

  @ViewChild(MatPaginator) paginator!: MatPaginator;
  @ViewChild(MatSort) sort!: MatSort;

  private destroy$ = new Subject<void>();

  constructor(
    private apiService: ApiService,
    private notification: NotificationService
  ) {}

  ngOnInit(): void {
    this.loadAuditLog();
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
  }

  loadAuditLog(): void {
    this.isLoading = true;
    const params: any = {
      page: this.pageIndex,
      size: this.pageSize,
    };

    const formValues = this.filterForm.value;
    if (formValues.search) params.search = formValues.search;
    if (formValues.eventType) params.eventTypes = formValues.eventType;
    if (formValues.actorName) params.actorId = formValues.actorName;
    if (formValues.startDate) params.startDate = new Date(formValues.startDate).toISOString();
    if (formValues.endDate) params.endDate = new Date(formValues.endDate).toISOString();

    if (this.sort?.active) {
      params.sort = this.sort.active;
      params.direction = this.sort.direction.toUpperCase();
    }

    this.apiService
      .get<PagedResponse<AuditEvent>>('/audit', params)
      .pipe(
        takeUntil(this.destroy$),
        finalize(() => (this.isLoading = false))
      )
      .subscribe({
        next: (response) => {
          this.dataSource.data = response.content;
          this.totalElements = response.totalElements;
        },
        error: () => {
          this.notification.error('Failed to load audit log');
        },
      });
  }

  onPageChange(event: any): void {
    this.pageIndex = event.pageIndex;
    this.pageSize = event.pageSize;
    this.loadAuditLog();
  }

  applyFilters(): void {
    this.pageIndex = 0;
    if (this.paginator) this.paginator.firstPage();
    this.loadAuditLog();
  }

  clearFilters(): void {
    this.filterForm.reset();
    this.pageIndex = 0;
    if (this.paginator) this.paginator.firstPage();
    this.loadAuditLog();
  }

  toggleRow(element: AuditEvent): void {
    this.expandedElement = this.expandedElement === element ? null : element;
  }

  formatDetails(details: any): string {
    if (!details) return '-';
    return JSON.stringify(details, null, 2);
  }
}
