import { Component, OnInit, OnDestroy } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { Subject } from 'rxjs';
import { takeUntil, finalize, switchMap } from 'rxjs/operators';
import { MatDialog } from '@angular/material/dialog';
import { ApiService } from '../../core/services/api.service';
import { NotificationService } from '../../core/services/notification.service';
import { Supplier, SupplierStatus } from '../../core/models/supplier.model';
import { SupplierDocument } from '../../core/models/document.model';
import { ConfirmDialogComponent } from '../../shared/components/confirm-dialog/confirm-dialog.component';

@Component({
  selector: 'app-supplier-detail',
  templateUrl: './supplier-detail.component.html',
  styleUrls: ['./supplier-detail.component.scss'],
})
export class SupplierDetailComponent implements OnInit, OnDestroy {
  supplier: Supplier | null = null;
  documents: SupplierDocument[] = [];
  isLoading = true;
  isLoadingDocs = false;
  supplierId = '';

  displayedDocColumns: string[] = [
    'documentName',
    'status',
    'currentVersion',
    'expirationDate',
    'uploadedAt',
    'actions',
  ];

  private destroy$ = new Subject<void>();

  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private apiService: ApiService,
    private notification: NotificationService,
    private dialog: MatDialog
  ) {}

  ngOnInit(): void {
    this.route.paramMap.pipe(takeUntil(this.destroy$)).subscribe((params) => {
      this.supplierId = params.get('id') || '';
      if (this.supplierId) {
        this.loadSupplier();
        this.loadDocuments();
      }
    });
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
  }

  loadSupplier(): void {
    this.isLoading = true;
    this.apiService
      .get<Supplier>(`/suppliers/${this.supplierId}`)
      .pipe(
        takeUntil(this.destroy$),
        finalize(() => (this.isLoading = false))
      )
      .subscribe({
        next: (data) => {
          this.supplier = data;
        },
        error: () => {
          this.notification.error('Failed to load supplier details');
          this.router.navigate(['/suppliers']);
        },
      });
  }

  loadDocuments(): void {
    this.isLoadingDocs = true;
    this.apiService
      .get<SupplierDocument[]>(`/suppliers/${this.supplierId}/documents`)
      .pipe(
        takeUntil(this.destroy$),
        finalize(() => (this.isLoadingDocs = false))
      )
      .subscribe({
        next: (data) => {
          this.documents = data;
        },
      });
  }

  editSupplier(): void {
    this.router.navigate(['/suppliers', this.supplierId, 'edit']);
  }

  toggleBlock(): void {
    if (!this.supplier) return;

    const isBlocked = this.supplier.status === SupplierStatus.BLOCKED;
    const dialogRef = this.dialog.open(ConfirmDialogComponent, {
      width: '400px',
      data: {
        title: isBlocked ? 'Unblock Supplier' : 'Block Supplier',
        message: isBlocked
          ? `Are you sure you want to unblock ${this.supplier.name}?`
          : `Are you sure you want to block ${this.supplier.name}?`,
        confirmText: isBlocked ? 'Unblock' : 'Block',
        confirmColor: isBlocked ? 'primary' : 'warn',
        icon: isBlocked ? 'lock_open' : 'block',
      },
    });

    dialogRef.afterClosed().pipe(takeUntil(this.destroy$)).subscribe((result) => {
      if (result) {
        const newStatus = isBlocked ? SupplierStatus.ACTIVE : SupplierStatus.BLOCKED;
        this.apiService
          .patch<Supplier>(`/suppliers/${this.supplierId}/status`, { status: newStatus })
          .pipe(takeUntil(this.destroy$))
          .subscribe({
            next: () => {
              this.notification.success(
                `Supplier ${isBlocked ? 'unblocked' : 'blocked'} successfully`
              );
              this.loadSupplier();
            },
            error: () => {
              this.notification.error('Failed to update supplier status');
            },
          });
      }
    });
  }

  viewDocument(docId: string): void {
    this.router.navigate(['/documents', docId]);
  }

  uploadDocuments(): void {
    this.router.navigate(['/documents/upload'], {
      queryParams: { supplierId: this.supplierId },
    });
  }

  goBack(): void {
    this.router.navigate(['/suppliers']);
  }

  getComplianceColor(score: number): string {
    if (score >= 80) return 'primary';
    if (score >= 50) return 'accent';
    return 'warn';
  }
}
