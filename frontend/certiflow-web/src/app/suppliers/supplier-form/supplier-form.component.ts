import { Component, OnInit, OnDestroy } from '@angular/core';
import { FormBuilder, FormGroup, Validators, FormArray } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { Subject } from 'rxjs';
import { takeUntil, finalize } from 'rxjs/operators';
import { ApiService } from '../../core/services/api.service';
import { NotificationService } from '../../core/services/notification.service';
import { SupplierCategory } from '../../core/models/supplier.model';

@Component({
  selector: 'app-supplier-form',
  templateUrl: './supplier-form.component.html',
  styles: [
    `
      .form-card {
        max-width: 800px;
        margin: 0 auto;
      }
      .form-row {
        display: grid;
        grid-template-columns: 1fr 1fr;
        gap: 16px;
      }
      .form-section {
        margin-top: 24px;
        padding-top: 16px;
        border-top: 1px solid rgba(0, 0, 0, 0.08);
      }
      .form-section-title {
        font-size: 16px;
        font-weight: 500;
        margin: 0 0 16px;
        color: rgba(0, 0, 0, 0.87);
      }
      .contact-row {
        display: grid;
        grid-template-columns: 1fr 1fr 1fr;
        gap: 12px;
        align-items: center;
        padding: 8px 0;
        border-bottom: 1px solid rgba(0, 0, 0, 0.04);
      }
      .form-actions {
        display: flex;
        justify-content: flex-end;
        gap: 12px;
        margin-top: 24px;
      }
      @media (max-width: 599px) {
        .form-row, .contact-row {
          grid-template-columns: 1fr;
        }
      }
    `,
  ],
})
export class SupplierFormComponent implements OnInit, OnDestroy {
  supplierForm: FormGroup;
  isEditMode = false;
  supplierId = '';
  isLoading = false;
  isSubmitting = false;
  categories: SupplierCategory[] = [];

  private destroy$ = new Subject<void>();

  constructor(
    private fb: FormBuilder,
    private route: ActivatedRoute,
    private router: Router,
    private apiService: ApiService,
    private notification: NotificationService
  ) {
    this.supplierForm = this.fb.group({
      name: ['', [Validators.required, Validators.maxLength(200)]],
      documentNumber: ['', [Validators.required, Validators.maxLength(20)]],
      email: ['', [Validators.required, Validators.email]],
      phone: ['', Validators.maxLength(20)],
      categoryId: ['', Validators.required],
      contacts: this.fb.array([]),
    });
  }

  get contacts(): FormArray {
    return this.supplierForm.get('contacts') as FormArray;
  }

  ngOnInit(): void {
    this.loadCategories();

    this.route.paramMap.pipe(takeUntil(this.destroy$)).subscribe((params) => {
      this.supplierId = params.get('id') || '';
      this.isEditMode = !!this.supplierId;

      if (this.isEditMode) {
        this.loadSupplier();
      }
    });
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
  }

  loadCategories(): void {
    this.apiService
      .get<SupplierCategory[]>('/supplier-categories')
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: (data) => {
          this.categories = data.filter((c) => c.active);
        },
      });
  }

  loadSupplier(): void {
    this.isLoading = true;
    this.apiService
      .get<any>(`/suppliers/${this.supplierId}`)
      .pipe(
        takeUntil(this.destroy$),
        finalize(() => (this.isLoading = false))
      )
      .subscribe({
        next: (supplier) => {
          this.supplierForm.patchValue({
            name: supplier.name,
            documentNumber: supplier.documentNumber,
            email: supplier.email,
            phone: supplier.phone,
            categoryId: supplier.categoryId,
          });

          if (supplier.contacts?.length) {
            supplier.contacts.forEach((contact: any) => {
              this.addContact(contact);
            });
          }
        },
        error: () => {
          this.notification.error('Failed to load supplier');
          this.router.navigate(['/suppliers']);
        },
      });
  }

  addContact(contact?: any): void {
    this.contacts.push(
      this.fb.group({
        name: [contact?.name || '', Validators.required],
        email: [contact?.email || '', [Validators.required, Validators.email]],
        phone: [contact?.phone || '', Validators.required],
        role: [contact?.role || '', Validators.required],
        isPrimary: [contact?.isPrimary || false],
      })
    );
  }

  removeContact(index: number): void {
    this.contacts.removeAt(index);
  }

  onSubmit(): void {
    if (this.supplierForm.invalid) return;

    this.isSubmitting = true;
    const data = this.supplierForm.value;

    const request = this.isEditMode
      ? this.apiService.put(`/suppliers/${this.supplierId}`, data)
      : this.apiService.post('/suppliers', data);

    request
      .pipe(
        takeUntil(this.destroy$),
        finalize(() => (this.isSubmitting = false))
      )
      .subscribe({
        next: () => {
          this.notification.success(
            `Supplier ${this.isEditMode ? 'updated' : 'created'} successfully`
          );
          this.router.navigate(['/suppliers']);
        },
        error: (err) => {
          this.notification.error(
            err.error?.message || `Failed to ${this.isEditMode ? 'update' : 'create'} supplier`
          );
        },
      });
  }

  onCancel(): void {
    this.router.navigate(['/suppliers']);
  }
}
