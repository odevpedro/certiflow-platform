import { Component, OnInit, OnDestroy } from '@angular/core';
import { Subject } from 'rxjs';
import { takeUntil, finalize } from 'rxjs/operators';
import { Router } from '@angular/router';
import { MatDialog } from '@angular/material/dialog';
import { ApiService } from '../../core/services/api.service';
import { NotificationService } from '../../core/services/notification.service';
import { SupplierCategory } from '../../core/models/supplier.model';
import { ConfirmDialogComponent } from '../../shared/components/confirm-dialog/confirm-dialog.component';

@Component({
  selector: 'app-category-list',
  templateUrl: './category-list.component.html',
  styles: [
    `
      .category-name {
        color: #3f51b5;
        cursor: pointer;
        font-weight: 500;
      }
      .category-name:hover {
        text-decoration: underline;
      }
      .loading-shade {
        display: flex;
        justify-content: center;
        padding: 24px;
      }
      .inline-form {
        display: flex;
        gap: 12px;
        align-items: flex-start;
        margin-bottom: 16px;
        flex-wrap: wrap;
      }
      .inline-form mat-form-field {
        flex: 1;
        min-width: 200px;
      }
    `,
  ],
})
export class CategoryListComponent implements OnInit, OnDestroy {
  categories: SupplierCategory[] = [];
  isLoading = false;
  showCreateForm = false;
  isSubmitting = false;
  newCategoryName = '';
  newCategoryDescription = '';

  displayedColumns: string[] = ['name', 'description', 'documents', 'active', 'actions'];

  private destroy$ = new Subject<void>();

  constructor(
    private apiService: ApiService,
    private router: Router,
    private notification: NotificationService,
    private dialog: MatDialog
  ) {}

  ngOnInit(): void {
    this.loadCategories();
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
  }

  loadCategories(): void {
    this.isLoading = true;
    this.apiService
      .get<SupplierCategory[]>('/supplier-categories')
      .pipe(
        takeUntil(this.destroy$),
        finalize(() => (this.isLoading = false))
      )
      .subscribe({
        next: (data) => {
          this.categories = data;
        },
        error: () => {
          this.notification.error('Failed to load categories');
        },
      });
  }

  viewCategory(id: string): void {
    this.router.navigate(['/categories', id]);
  }

  toggleActive(category: SupplierCategory): void {
    this.apiService
      .patch<SupplierCategory>(`/supplier-categories/${category.id}`, {
        active: !category.active,
      })
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: () => {
          this.notification.success('Category updated');
          this.loadCategories();
        },
        error: () => {
          this.notification.error('Failed to update category');
        },
      });
  }

  deleteCategory(category: SupplierCategory): void {
    const dialogRef = this.dialog.open(ConfirmDialogComponent, {
      width: '400px',
      data: {
        title: 'Delete Category',
        message: `Are you sure you want to delete "${category.name}"?`,
        confirmText: 'Delete',
        confirmColor: 'warn',
        icon: 'delete',
      },
    });

    dialogRef.afterClosed().pipe(takeUntil(this.destroy$)).subscribe((result) => {
      if (result) {
        this.apiService
          .delete(`/supplier-categories/${category.id}`)
          .pipe(takeUntil(this.destroy$))
          .subscribe({
            next: () => {
              this.notification.success('Category deleted');
              this.loadCategories();
            },
            error: () => {
              this.notification.error('Failed to delete category');
            },
          });
      }
    });
  }

  createCategory(): void {
    if (!this.newCategoryName.trim()) return;

    this.isSubmitting = true;
    this.apiService
      .post<SupplierCategory>('/supplier-categories', {
        name: this.newCategoryName.trim(),
        description: this.newCategoryDescription.trim(),
      })
      .pipe(
        takeUntil(this.destroy$),
        finalize(() => (this.isSubmitting = false))
      )
      .subscribe({
        next: () => {
          this.notification.success('Category created');
          this.newCategoryName = '';
          this.newCategoryDescription = '';
          this.showCreateForm = false;
          this.loadCategories();
        },
        error: () => {
          this.notification.error('Failed to create category');
        },
      });
  }
}
