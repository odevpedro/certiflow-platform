import { Component, OnInit, OnDestroy } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { FormBuilder, FormGroup, Validators, FormArray } from '@angular/forms';
import { Subject } from 'rxjs';
import { takeUntil, finalize } from 'rxjs/operators';
import { ApiService } from '../../core/services/api.service';
import { NotificationService } from '../../core/services/notification.service';
import { SupplierCategory, RequiredDocument } from '../../core/models/supplier.model';

@Component({
  selector: 'app-category-detail',
  templateUrl: './category-detail.component.html',
  styles: [
    `
      .category-detail { max-width: 900px; margin: 0 auto; }
      .loading-shade { display: flex; justify-content: center; padding: 80px 0; }
      .meta-info { display: flex; gap: 24px; flex-wrap: wrap; }
      .meta-item { display: flex; flex-direction: column; }
      .meta-label { font-size: 12px; color: rgba(0,0,0,0.54); }
      .meta-value { font-size: 14px; font-weight: 500; }
      .doc-row { display: grid; grid-template-columns: 2fr 1fr 1fr 80px; gap: 12px; align-items: center; padding: 12px 0; border-bottom: 1px solid rgba(0,0,0,0.06); }
      .doc-row-header { font-size: 13px; font-weight: 500; color: rgba(0,0,0,0.54); }
      .inline-edit { display: grid; grid-template-columns: 2fr 1fr 1fr auto; gap: 12px; align-items: flex-start; padding: 16px; background: #f5f5f5; border-radius: 4px; margin-bottom: 12px; }
      .form-actions { display: flex; justify-content: flex-end; gap: 12px; margin-top: 24px; }
      @media (max-width: 768px) {
        .doc-row, .inline-edit { grid-template-columns: 1fr; }
      }
    `,
  ],
})
export class CategoryDetailComponent implements OnInit, OnDestroy {
  category: SupplierCategory | null = null;
  isLoading = true;
  isEditing = false;
  isSubmitting = false;
  showAddDoc = false;

  editForm: FormGroup;
  newDocForm: FormGroup;

  displayedDocColumns: string[] = ['name', 'mandatory', 'fileTypes', 'actions'];

  private destroy$ = new Subject<void>();

  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private apiService: ApiService,
    private notification: NotificationService,
    private fb: FormBuilder
  ) {
    this.editForm = this.fb.group({
      name: ['', Validators.required],
      description: [''],
    });

    this.newDocForm = this.fb.group({
      name: ['', Validators.required],
      description: [''],
      mandatory: [true],
      fileTypes: ['.pdf,.doc,.docx'],
      maxFileSize: [10485760],
      validityDays: [365],
      order: [0],
    });
  }

  get requiredDocuments(): RequiredDocument[] {
    return this.category?.requiredDocuments || [];
  }

  ngOnInit(): void {
    this.route.paramMap.pipe(takeUntil(this.destroy$)).subscribe((params) => {
      const id = params.get('id') || '';
      this.loadCategory(id);
    });
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
  }

  loadCategory(id: string): void {
    this.isLoading = true;
    this.apiService
      .get<SupplierCategory>(`/supplier-categories/${id}`)
      .pipe(
        takeUntil(this.destroy$),
        finalize(() => (this.isLoading = false))
      )
      .subscribe({
        next: (data) => {
          this.category = data;
          this.editForm.patchValue({
            name: data.name,
            description: data.description,
          });
        },
        error: () => {
          this.notification.error('Failed to load category');
          this.router.navigate(['/categories']);
        },
      });
  }

  toggleEdit(): void {
    this.isEditing = !this.isEditing;
    if (this.isEditing && this.category) {
      this.editForm.patchValue({
        name: this.category.name,
        description: this.category.description,
      });
    }
  }

  saveCategory(): void {
    if (this.editForm.invalid || !this.category) return;

    this.isSubmitting = true;
    this.apiService
      .put<SupplierCategory>(`/supplier-categories/${this.category.id}`, this.editForm.value)
      .pipe(
        takeUntil(this.destroy$),
        finalize(() => (this.isSubmitting = false))
      )
      .subscribe({
        next: (data) => {
          this.category = data;
          this.isEditing = false;
          this.notification.success('Category updated');
        },
        error: () => {
          this.notification.error('Failed to update category');
        },
      });
  }

  addDocument(): void {
    if (this.newDocForm.invalid || !this.category) return;

    const docs = this.requiredDocuments;
    const newDoc = {
      ...this.newDocForm.value,
      id: '',
      order: docs.length + 1,
      fileTypes: this.newDocForm.value.fileTypes.split(',').map((s: string) => s.trim()),
    };

    this.isSubmitting = true;
    this.apiService
      .post<SupplierCategory>(
        `/supplier-categories/${this.category.id}/documents`,
        newDoc
      )
      .pipe(
        takeUntil(this.destroy$),
        finalize(() => (this.isSubmitting = false))
      )
      .subscribe({
        next: (data) => {
          this.category = data;
          this.showAddDoc = false;
          this.newDocForm.reset({
            mandatory: true,
            fileTypes: '.pdf,.doc,.docx',
            maxFileSize: 10485760,
            validityDays: 365,
            order: 0,
          });
          this.notification.success('Document requirement added');
        },
        error: () => {
          this.notification.error('Failed to add document requirement');
        },
      });
  }

  removeDocument(docId: string): void {
    if (!this.category) return;

    this.apiService
      .delete(`/supplier-categories/${this.category.id}/documents/${docId}`)
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: (data) => {
          this.category = data as SupplierCategory;
          this.notification.success('Document requirement removed');
        },
        error: () => {
          this.notification.error('Failed to remove document requirement');
        },
      });
  }

  goBack(): void {
    this.router.navigate(['/categories']);
  }
}
