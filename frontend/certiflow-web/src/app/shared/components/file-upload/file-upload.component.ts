import {
  Component,
  Input,
  Output,
  EventEmitter,
  ViewChild,
  ElementRef,
} from '@angular/core';
import { MatDialog } from '@angular/material/dialog';

export interface FileUploadConfig {
  acceptedFileTypes: string[];
  maxFileSize: number;
  multiple: boolean;
}

@Component({
  selector: 'app-file-upload',
  templateUrl: './file-upload.component.html',
  styles: [
    `
      .upload-zone {
        border: 2px dashed rgba(0, 0, 0, 0.2);
        border-radius: 8px;
        padding: 32px;
        text-align: center;
        cursor: pointer;
        transition: all 0.2s;
        background: #fafafa;
      }
      .upload-zone:hover,
      .upload-zone.dragover {
        border-color: #3f51b5;
        background: rgba(63, 81, 181, 0.04);
      }
      .upload-zone.has-error {
        border-color: #f44336;
        background: rgba(244, 67, 54, 0.04);
      }
      .upload-icon {
        font-size: 48px;
        width: 48px;
        height: 48px;
        color: rgba(0, 0, 0, 0.3);
        margin-bottom: 8px;
      }
      .upload-text {
        font-size: 14px;
        color: rgba(0, 0, 0, 0.6);
        margin: 0;
      }
      .upload-hint {
        font-size: 12px;
        color: rgba(0, 0, 0, 0.4);
        margin: 4px 0 0;
      }
      .file-list {
        margin-top: 12px;
      }
      .file-item {
        display: flex;
        align-items: center;
        gap: 8px;
        padding: 8px 12px;
        background: #fff;
        border: 1px solid rgba(0, 0, 0, 0.08);
        border-radius: 4px;
        margin-bottom: 4px;
      }
      .file-item .file-info {
        flex: 1;
      }
      .file-item .file-name {
        font-size: 13px;
        font-weight: 500;
        margin: 0;
      }
      .file-item .file-size {
        font-size: 11px;
        color: rgba(0, 0, 0, 0.4);
        margin: 0;
      }
      .error-text {
        font-size: 12px;
        color: #f44336;
        margin: 4px 0 0;
      }
    `,
  ],
})
export class FileUploadComponent {
  @ViewChild('fileInput') fileInput!: ElementRef<HTMLInputElement>;

  @Input() config: FileUploadConfig = {
    acceptedFileTypes: ['*'],
    maxFileSize: 10485760,
    multiple: false,
  };

  @Input() label = 'Drop files here';
  @Input() hint = '';
  @Output() filesSelected = new EventEmitter<File[]>();
  @Output() fileRemoved = new EventEmitter<number>();

  selectedFiles: File[] = [];
  errorMessage = '';
  isDragover = false;

  constructor() {}

  onDragOver(event: DragEvent): void {
    event.preventDefault();
    event.stopPropagation();
    this.isDragover = true;
  }

  onDragLeave(event: DragEvent): void {
    event.preventDefault();
    event.stopPropagation();
    this.isDragover = false;
  }

  onDrop(event: DragEvent): void {
    event.preventDefault();
    event.stopPropagation();
    this.isDragover = false;

    if (event.dataTransfer?.files) {
      this.handleFiles(Array.from(event.dataTransfer.files));
    }
  }

  onFileSelect(event: Event): void {
    const input = event.target as HTMLInputElement;
    if (input.files) {
      this.handleFiles(Array.from(input.files));
    }
    if (this.fileInput) {
      this.fileInput.nativeElement.value = '';
    }
  }

  private handleFiles(files: File[]): void {
    this.errorMessage = '';

    if (!this.config.multiple) {
      this.selectedFiles = [];
    }

    for (const file of files) {
      if (this.config.acceptedFileTypes[0] !== '*') {
        const ext = file.name.split('.').pop()?.toLowerCase();
        const accepted = this.config.acceptedFileTypes.some((type) => {
          if (type.startsWith('.')) {
            return `.${ext}` === type;
          }
          return file.type === type;
        });

        if (!accepted) {
          this.errorMessage = `File type not accepted: ${file.name}`;
          continue;
        }
      }

      if (file.size > this.config.maxFileSize) {
        this.errorMessage = `File too large: ${file.name} (max ${this.formatSize(this.config.maxFileSize)})`;
        continue;
      }

      this.selectedFiles.push(file);
    }

    if (this.selectedFiles.length > 0) {
      this.filesSelected.emit(this.selectedFiles);
    }
  }

  removeFile(index: number): void {
    this.selectedFiles.splice(index, 1);
    this.fileRemoved.emit(index);
  }

  formatSize(bytes: number): string {
    if (bytes === 0) return '0 Bytes';
    const k = 1024;
    const sizes = ['Bytes', 'KB', 'MB', 'GB'];
    const i = Math.floor(Math.log(bytes) / Math.log(k));
    return parseFloat((bytes / Math.pow(k, i)).toFixed(2)) + ' ' + sizes[i];
  }
}
