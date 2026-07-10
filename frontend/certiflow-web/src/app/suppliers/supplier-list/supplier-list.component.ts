import { Component, OnInit, OnDestroy, ViewChild, AfterViewInit } from '@angular/core';
import { Subject } from 'rxjs';
import { takeUntil, finalize, debounceTime, distinctUntilChanged } from 'rxjs/operators';
import { MatPaginator } from '@angular/material/paginator';
import { MatSort } from '@angular/material/sort';
import { MatTableDataSource } from '@angular/material/table';
import { FormControl } from '@angular/forms';
import { Router } from '@angular/router';
import { ApiService } from '../../core/services/api.service';
import { NotificationService } from '../../core/services/notification.service';
import { Supplier, SupplierStatus } from '../../core/models/supplier.model';
import { PagedResponse } from '../../core/models/pagination.model';

@Component({
  selector: 'app-supplier-list',
  templateUrl: './supplier-list.component.html',
  styleUrls: ['./supplier-list.component.scss'],
})
export class SupplierListComponent implements OnInit, OnDestroy, AfterViewInit {
  displayedColumns: string[] = [
    'name',
    'documentNumber',
    'categoryName',
    'status',
    'complianceScore',
    'actions',
  ];
  dataSource = new MatTableDataSource<Supplier>();
  totalElements = 0;
  pageSize = 10;
  pageIndex = 0;
  isLoading = false;

  searchControl = new FormControl('');
  statusFilter = new FormControl('');

  supplierStatuses = Object.values(SupplierStatus);

  @ViewChild(MatPaginator) paginator!: MatPaginator;
  @ViewChild(MatSort) sort!: MatSort;

  private destroy$ = new Subject<void>();

  constructor(
    private apiService: ApiService,
    private router: Router,
    private notification: NotificationService
  ) {}

  ngOnInit(): void {
    this.loadSuppliers();

    this.searchControl.valueChanges
      .pipe(debounceTime(400), distinctUntilChanged(), takeUntil(this.destroy$))
      .subscribe(() => {
        this.pageIndex = 0;
        if (this.paginator) this.paginator.firstPage();
        this.loadSuppliers();
      });

    this.statusFilter.valueChanges
      .pipe(takeUntil(this.destroy$))
      .subscribe(() => {
        this.pageIndex = 0;
        if (this.paginator) this.paginator.firstPage();
        this.loadSuppliers();
      });
  }

  ngAfterViewInit(): void {
    this.sort.sortChange.pipe(takeUntil(this.destroy$)).subscribe(() => {
      this.paginator.firstPage();
      this.loadSuppliers();
    });
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
  }

  loadSuppliers(): void {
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
      .get<PagedResponse<Supplier>>('/suppliers', params)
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
          this.notification.error('Failed to load suppliers');
        },
      });
  }

  onPageChange(event: any): void {
    this.pageIndex = event.pageIndex;
    this.pageSize = event.pageSize;
    this.loadSuppliers();
  }

  viewSupplier(id: string): void {
    this.router.navigate(['/suppliers', id]);
  }

  editSupplier(id: string): void {
    this.router.navigate(['/suppliers', id, 'edit']);
  }

  createSupplier(): void {
    this.router.navigate(['/suppliers/new']);
  }

  toggleSupplierStatus(supplier: Supplier): void {
    const newStatus =
      supplier.status === SupplierStatus.ACTIVE
        ? SupplierStatus.BLOCKED
        : SupplierStatus.ACTIVE;
    const action = newStatus === SupplierStatus.BLOCKED ? 'block' : 'unblock';

    this.apiService
      .patch<Supplier>(`/suppliers/${supplier.id}/status`, { status: newStatus })
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: () => {
          this.notification.success(
            `Supplier ${action === 'block' ? 'blocked' : 'unblocked'} successfully`
          );
          this.loadSuppliers();
        },
        error: () => {
          this.notification.error(`Failed to ${action} supplier`);
        },
      });
  }

  getComplianceColor(score: number): string {
    if (score >= 80) return 'primary';
    if (score >= 50) return 'accent';
    return 'warn';
  }
}
