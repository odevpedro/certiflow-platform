import { NgModule } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ReactiveFormsModule } from '@angular/forms';
import { RouterModule } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatCardModule } from '@angular/material/card';
import { MatDialogModule } from '@angular/material/dialog';
import { MatTooltipModule } from '@angular/material/tooltip';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';

import { PageHeaderComponent } from './components/page-header/page-header.component';
import { StatusBadgeComponent } from './components/status-badge/status-badge.component';
import { ConfirmDialogComponent } from './components/confirm-dialog/confirm-dialog.component';
import { EmptyStateComponent } from './components/empty-state/empty-state.component';
import { FileUploadComponent } from './components/file-upload/file-upload.component';
import { StatusLabelPipe } from './pipes/status-label.pipe';
import { DateFormatPipe } from './pipes/date-format.pipe';

const components = [
  PageHeaderComponent,
  StatusBadgeComponent,
  ConfirmDialogComponent,
  EmptyStateComponent,
  FileUploadComponent,
];

const pipes = [StatusLabelPipe, DateFormatPipe];

@NgModule({
  declarations: [...components, ...pipes],
  imports: [
    CommonModule,
    ReactiveFormsModule,
    RouterModule,
    MatButtonModule,
    MatIconModule,
    MatCardModule,
    MatDialogModule,
    MatTooltipModule,
    MatProgressBarModule,
    MatFormFieldModule,
    MatInputModule,
  ],
  exports: [...components, ...pipes],
})
export class SharedModule {}
