import { Component, OnInit, OnDestroy } from '@angular/core';
import { Subject } from 'rxjs';
import { takeUntil, finalize } from 'rxjs/operators';
import { ApiService } from '../../core/services/api.service';
import { NotificationService } from '../../core/services/notification.service';
import { SupplierDocument, UploadUrlResponse } from '../../core/models/document.model';

@Component({
  selector: 'app-supplier-documents',
  templateUrl: './supplier-documents.component.html',
  styles: [
    `
      .loading-shade { display: flex; justify-content: center; padding: 24px; }
      .doc-row { display: flex; align-items: center; gap: 12px; padding: 12px 0; border-bottom: 1px solid rgba(0,0,0,0.06); }
      .doc-row:last-child { border-bottom: none; }
      .doc-icon { color: rgba(0,0,0,0.3); }
      .doc-info { flex: 1; }
      .doc-name { font-weight: 500; font-size: 14px; }
      .doc-meta { font-size: 12px; color: rgba(0,0,0,0.54); }
      .upload-section { margin-top: 16px; padding: 16px; background: #f5f5f5; border-radius: 4px; }
    `,
  ],
})
export class SupplierDocumentsComponent implements OnInit, OnDestroy {
  documents: SupplierDocument[] = [];
  isLoading = true;
  selectedFile: File | null = null;
  uploading = false;

  displayedColumns: string[] = ['name', 'status', 'version', 'expiration', 'actions'];

  private destroy$ = new Subject<void>();

  constructor(
    private apiService: ApiService,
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
    this.apiService
      .get<SupplierDocument[]>('/supplier-portal/documents')
      .pipe(
        takeUntil(this.destroy$),
        finalize(() => (this.isLoading = false))
      )
      .subscribe({
        next: (data) => {
          this.documents = data;
        },
        error: () => {
          this.notification.error('Failed to load documents');
        },
      });
  }

  onFileSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    if (input.files?.length) {
      this.selectedFile = input.files[0];
    }
  }

  uploadDocument(): void {
    if (!this.selectedFile) return;

    this.uploading = true;
    this.apiService
      .post<UploadUrlResponse>('/supplier-portal/documents/upload-url', {
        fileName: this.selectedFile.name,
        fileSize: this.selectedFile.size,
        fileType: this.selectedFile.type,
      })
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: (response) => {
          const xhr = new XMLHttpRequest();
          xhr.open('PUT', response.uploadUrl, true);

          xhr.onload = () => {
            if (xhr.status >= 200 && xhr.status < 300) {
              this.apiService
                .post(`/supplier-portal/documents/${response.documentId}/complete`, {
                  fileKey: response.fileKey,
                  fileSize: this.selectedFile!.size,
                  fileType: this.selectedFile!.type,
                })
                .pipe(
                  takeUntil(this.destroy$),
                  finalize(() => {
                    this.uploading = false;
                    this.selectedFile = null;
                  })
                )
                .subscribe({
                  next: () => {
                    this.notification.success('Document uploaded');
                    this.loadDocuments();
                  },
                  error: () => {
                    this.notification.error('Failed to complete upload');
                  },
                });
            } else {
              this.uploading = false;
              this.notification.error('Upload failed');
            }
          };

          xhr.onerror = () => {
            this.uploading = false;
            this.notification.error('Upload failed');
          };

          xhr.send(this.selectedFile);
        },
        error: () => {
          this.uploading = false;
          this.notification.error('Failed to get upload URL');
        },
      });
  }

  removeFile(): void {
    this.selectedFile = null;
  }
}
