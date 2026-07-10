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
import { SupplierDocument, DocumentStatus } from '../../core/models/document.model';
import { PagedResponse } from '../../core/models/pagination.model';

@Component({
  selector: 'app-document-list',
  templateUrl: './document-list.component.html',
  styles: [
    `
      .filters-row { display: flex; gap: 16px; align-items: flex-start; flex-wrap: wrap; }
      .filter-search { min-width: 280px; flex: 1; }
      .filter-status { min-width: 180px; }
      .loading-shade { display: flex; justify-content: center; padding: 24px; }
      .supplier-link { color: #3f51b5; cursor: pointer; font-weight: 500; }
      .supplier-link:hover { text-decoration: underline; }
      .mat-mdc-row:hover { background: rgba(0, 0, 0, 0.04); }
      @media (max-width: 768px) {
        .filter-search, .filter-status { min-width: 100%; width: 100%; }
      }
    `,
  ],
})
export class DocumentListComponent implements OnInit, OnDestroy {
  displayedColumns: string[] = [
    'documentName',
    'supplierName',
    'status',
    'currentVersion',
    'expirationDate',
    'uploadedAt',
    'actions',
  ];
  dataSource = new MatTableDataSource<SupplierDocument>();
  totalElements = 0;
  pageSize = 10;
  pageIndex = 0;
  isLoading = false;

  searchControl = new FormControl('');
  statusFilter = new FormControl('');

  documentStatuses = Object.values(DocumentStatus);

  @ViewChild(MatPaginator) paginator!: MatPaginator;
  @ViewChild(MatSort) sort!: MatSort;

  private destroy$ = new Subject<void>();

  constructor(
    private apiService: ApiService,
    private router: Router,
    private notification: NotificationService
  ) {}

  ngOnInit(): void {
    this.loadDocuments();
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
  }

  loadDocuments(): void {
    this.isLoading = true;
    const params: any = {
      page: this.pageIndex,
      size: this.pageSize,
    };

    if (this.sort?.active) {
      params.sort = this.sort.active;
      params.direction = this.sort.direction.toUpperCase();
    }

    const search = this.searchControl.value;
    if (search) params.search = search;

    const status = this.statusFilter.value;
    if (status) params.status = status;

    this.apiService
      .get<PagedResponse<SupplierDocument>>('/documents', params)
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
          this.notification.error('Failed to load documents');
        },
      });
  }

  onPageChange(event: any): void {
    this.pageIndex = event.pageIndex;
    this.pageSize = event.pageSize;
    this.loadDocuments();
  }

  viewDocument(id: string): void {
    this.router.navigate(['/reviews', id]);
  }

  viewSupplier(id: string): void {
    this.router.navigate(['/suppliers', id]);
  }
}
