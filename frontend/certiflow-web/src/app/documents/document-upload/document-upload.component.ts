import { Component, OnInit, OnDestroy } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { Subject } from 'rxjs';
import { takeUntil, finalize } from 'rxjs/operators';
import { ApiService } from '../../core/services/api.service';
import { NotificationService } from '../../core/services/notification.service';
import { SupplierCategory, RequiredDocument } from '../../core/models/supplier.model';
import { UploadUrlResponse } from '../../core/models/document.model';

interface UploadItem {
  document: RequiredDocument;
  file?: File;
  status: 'pending' | 'uploading' | 'uploaded' | 'error';
  progress: number;
  error?: string;
}

@Component({
  selector: 'app-document-upload',
  templateUrl: './document-upload.component.html',
  styles: [
    `
      .upload-container { max-width: 800px; margin: 0 auto; }
      .upload-item { padding: 16px; border: 1px solid rgba(0,0,0,0.08); border-radius: 4px; margin-bottom: 12px; }
      .upload-item-header { display: flex; align-items: center; gap: 12px; margin-bottom: 8px; }
      .upload-item-header .doc-name { flex: 1; font-weight: 500; }
      .upload-item-header .mandatory-badge { font-size: 11px; }
      .upload-actions { display: flex; gap: 12px; margin-top: 24px; }
      .status-icon { font-size: 20px; width: 20px; height: 20px; }
      .status-uploaded { color: #4caf50; }
      .status-error { color: #f44336; }
      .status-uploading { color: #2196f3; }
      .loading-shade { display: flex; justify-content: center; padding: 48px; }
    `,
  ],
})
export class DocumentUploadComponent implements OnInit, OnDestroy {
  supplierId = '';
  supplierName = '';
  uploadItems: UploadItem[] = [];
  isLoading = true;
  isUploading = false;
  allUploaded = false;

  private destroy$ = new Subject<void>();

  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private apiService: ApiService,
    private notification: NotificationService
  ) {}

  ngOnInit(): void {
    this.route.queryParams.pipe(takeUntil(this.destroy$)).subscribe((params) => {
      this.supplierId = params['supplierId'] || '';
      if (!this.supplierId) {
        this.notification.error('No supplier selected');
        this.router.navigate(['/suppliers']);
        return;
      }
      this.loadRequirements();
    });
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
  }

  loadRequirements(): void {
    this.isLoading = true;

    this.apiService
      .get<any>(`/suppliers/${this.supplierId}`)
      .pipe(
        takeUntil(this.destroy$),
        finalize(() => (this.isLoading = false))
      )
      .subscribe({
        next: (supplier) => {
          this.supplierName = supplier.name;

          this.apiService
            .get<SupplierCategory>(`/supplier-categories/${supplier.categoryId}`)
            .pipe(takeUntil(this.destroy$))
            .subscribe({
              next: (category) => {
                this.uploadItems = (category.requiredDocuments || []).map((doc) => ({
                  document: doc,
                  status: 'pending' as const,
                  progress: 0,
                }));
              },
            });
        },
        error: () => {
          this.notification.error('Failed to load supplier');
          this.router.navigate(['/suppliers']);
        },
      });
  }

  onFileSelected(item: UploadItem, event: Event): void {
    const input = event.target as HTMLInputElement;
    if (input.files && input.files.length > 0) {
      const file = input.files[0];
      const maxSize = item.document.maxFileSize || 10485760;

      if (file.size > maxSize) {
        this.notification.error(`File too large. Max size: ${(maxSize / 1048576).toFixed(0)}MB`);
        return;
      }

      item.file = file;
      item.status = 'pending';
      item.error = undefined;
    }
  }

  removeFile(item: UploadItem): void {
    item.file = undefined;
    item.status = 'pending';
    item.progress = 0;
    item.error = undefined;
  }

  uploadAll(): void {
    const itemsToUpload = this.uploadItems.filter(
      (item) => item.file && item.status !== 'uploaded'
    );

    if (itemsToUpload.length === 0) {
      this.notification.warning('No files selected for upload');
      return;
    }

    this.isUploading = true;
    let completed = 0;

    itemsToUpload.forEach((item) => {
      this.uploadSingle(item)
        .pipe(takeUntil(this.destroy$))
        .subscribe({
          next: () => {
            completed++;
            if (completed === itemsToUpload.length) {
              this.isUploading = false;
              this.allUploaded = true;
              this.notification.success('All documents uploaded successfully');
            }
          },
          error: (err) => {
            completed++;
            item.status = 'error';
            item.error = err.message || 'Upload failed';
            if (completed === itemsToUpload.length) {
              this.isUploading = false;
              this.notification.error('Some documents failed to upload');
            }
          },
        });
    });
  }

  private uploadSingle(item: UploadItem): Subject<void> {
    const result = new Subject<void>();
    const file = item.file!;

    item.status = 'uploading';
    item.progress = 10;

    this.apiService
      .post<UploadUrlResponse>(`/suppliers/${this.supplierId}/documents/upload-url`, {
        requiredDocumentId: item.document.id,
        fileName: file.name,
        fileSize: file.size,
        fileType: file.type,
      })
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: (response) => {
          item.progress = 30;

          const xhr = new XMLHttpRequest();
          xhr.open('PUT', response.uploadUrl, true);

          xhr.upload.onprogress = (event) => {
            if (event.lengthComputable) {
              item.progress = 30 + Math.round((event.loaded / event.total) * 40);
            }
          };

          xhr.onload = () => {
            if (xhr.status >= 200 && xhr.status < 300) {
              item.progress = 80;

              this.apiService
                .post(`/suppliers/${this.supplierId}/documents/${response.documentId}/complete`, {
                  fileKey: response.fileKey,
                  fileSize: file.size,
                  fileType: file.type,
                })
                .pipe(takeUntil(this.destroy$))
                .subscribe({
                  next: () => {
                    item.progress = 100;
                    item.status = 'uploaded';
                    result.next();
                    result.complete();
                  },
                  error: (err) => {
                    result.error(err);
                  },
                });
            } else {
              result.error(new Error('S3 upload failed'));
            }
          };

          xhr.onerror = () => {
            result.error(new Error('Network error during upload'));
          };

          xhr.send(file);
        },
        error: (err) => {
          result.error(err);
        },
      });

    return result;
  }

  goToSupplier(): void {
    this.router.navigate(['/suppliers', this.supplierId]);
  }
}
