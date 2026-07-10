import { Component, OnInit, OnDestroy, ViewChild } from '@angular/core';
import { Subject } from 'rxjs';
import { takeUntil, finalize } from 'rxjs/operators';
import { MatPaginator } from '@angular/material/paginator';
import { MatSort } from '@angular/material/sort';
import { MatTableDataSource } from '@angular/material/table';
import { FormControl } from '@angular/forms';
import { Router } from '@angular/router';
import { ApiService } from '../../core/services/api.service';
import { NotificationService } from '../../core/services/notification.service';
import { ReviewTask, ReviewTaskStatus, ReviewPriority } from '../../core/models/review.model';
import { PagedResponse } from '../../core/models/pagination.model';

@Component({
  selector: 'app-review-queue',
  templateUrl: './review-queue.component.html',
  styles: [
    `
      .filters-row { display: flex; gap: 16px; align-items: flex-start; flex-wrap: wrap; margin-bottom: 16px; }
      .filter-search { min-width: 250px; flex: 1; }
      .filter-select { min-width: 160px; }
      .loading-shade { display: flex; justify-content: center; padding: 24px; }
      .supplier-link { color: #3f51b5; cursor: pointer; font-weight: 500; }
      .supplier-link:hover { text-decoration: underline; }
      .priority-chip { font-size: 11px; }
      .mat-mdc-row:hover { background: rgba(0, 0, 0, 0.04); cursor: pointer; }
      @media (max-width: 768px) {
        .filter-search, .filter-select { min-width: 100%; width: 100%; }
      }
    `,
  ],
})
export class ReviewQueueComponent implements OnInit, OnDestroy {
  displayedColumns: string[] = [
    'supplierName',
    'documentName',
    'priority',
    'status',
    'assignedToName',
    'createdAt',
    'actions',
  ];
  dataSource = new MatTableDataSource<ReviewTask>();
  totalElements = 0;
  pageSize = 10;
  pageIndex = 0;
  isLoading = false;

  searchControl = new FormControl('');
  statusFilter = new FormControl('');
  priorityFilter = new FormControl('');

  reviewStatuses = Object.values(ReviewTaskStatus);
  priorities = Object.values(ReviewPriority);

  @ViewChild(MatPaginator) paginator!: MatPaginator;
  @ViewChild(MatSort) sort!: MatSort;

  private destroy$ = new Subject<void>();

  constructor(
    private apiService: ApiService,
    private router: Router,
    private notification: NotificationService
  ) {}

  ngOnInit(): void {
    this.loadReviews();

    this.searchControl.valueChanges
      .pipe(takeUntil(this.destroy$))
      .subscribe(() => { this.pageIndex = 0; this.loadReviews(); });

    this.statusFilter.valueChanges
      .pipe(takeUntil(this.destroy$))
      .subscribe(() => { this.pageIndex = 0; this.loadReviews(); });

    this.priorityFilter.valueChanges
      .pipe(takeUntil(this.destroy$))
      .subscribe(() => { this.pageIndex = 0; this.loadReviews(); });
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
  }

  loadReviews(): void {
    this.isLoading = true;
    const params: any = { page: this.pageIndex, size: this.pageSize };

    if (this.searchControl.value) params.search = this.searchControl.value;
    if (this.statusFilter.value) params.status = this.statusFilter.value;
    if (this.priorityFilter.value) params.priority = this.priorityFilter.value;

    if (this.sort?.active) {
      params.sort = this.sort.active;
      params.direction = this.sort.direction.toUpperCase();
    }

    this.apiService
      .get<PagedResponse<ReviewTask>>('/reviews', params)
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
          this.notification.error('Failed to load review queue');
        },
      });
  }

  onPageChange(event: any): void {
    this.pageIndex = event.pageIndex;
    this.pageSize = event.pageSize;
    this.loadReviews();
  }

  openReview(id: string): void {
    this.router.navigate(['/reviews', id]);
  }

  getPriorityColor(priority: string): string {
    switch (priority) {
      case 'URGENT': return 'warn';
      case 'HIGH': return 'accent';
      case 'MEDIUM': return 'primary';
      default: return '';
    }
  }
}
