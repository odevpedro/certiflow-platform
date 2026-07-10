import { Component, OnInit, OnDestroy } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { FormBuilder, FormGroup, Validators } from '@angular/forms';
import { Subject } from 'rxjs';
import { takeUntil, finalize } from 'rxjs/operators';
import { DomSanitizer, SafeResourceUrl } from '@angular/platform-browser';
import { ApiService } from '../../core/services/api.service';
import { NotificationService } from '../../core/services/notification.service';
import { ReviewTask, ReviewTaskStatus } from '../../core/models/review.model';

@Component({
  selector: 'app-review-detail',
  templateUrl: './review-detail.component.html',
  styleUrls: ['./review-detail.component.scss'],
})
export class ReviewDetailComponent implements OnInit, OnDestroy {
  review: ReviewTask | null = null;
  reviewId = '';
  isLoading = true;
  isSubmitting = false;
  documentUrl: SafeResourceUrl | null = null;

  reviewForm: FormGroup;
  rejectForm: FormGroup;
  showRejectForm = false;

  private destroy$ = new Subject<void>();

  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private apiService: ApiService,
    private notification: NotificationService,
    private fb: FormBuilder,
    private sanitizer: DomSanitizer
  ) {
    this.reviewForm = this.fb.group({
      comment: [''],
    });

    this.rejectForm = this.fb.group({
      reason: ['', Validators.required],
      comment: [''],
    });
  }

  ngOnInit(): void {
    this.route.paramMap.pipe(takeUntil(this.destroy$)).subscribe((params) => {
      this.reviewId = params.get('id') || '';
      if (this.reviewId) {
        this.loadReview();
      }
    });
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
  }

  loadReview(): void {
    this.isLoading = true;
    this.apiService
      .get<ReviewTask>(`/reviews/${this.reviewId}`)
      .pipe(
        takeUntil(this.destroy$),
        finalize(() => (this.isLoading = false))
      )
      .subscribe({
        next: (data) => {
          this.review = data;
          this.loadDocumentPreview();
        },
        error: () => {
          this.notification.error('Failed to load review');
          this.router.navigate(['/reviews']);
        },
      });
  }

  loadDocumentPreview(): void {
    if (!this.review) return;

    this.apiService
      .get<{ url: string }>(`/documents/${this.review.documentId}/preview`)
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: (response) => {
          this.documentUrl = this.sanitizer.bypassSecurityTrustResourceUrl(response.url);
        },
        error: () => {
          this.documentUrl = null;
        },
      });
  }

  approve(): void {
    if (!this.review) return;

    this.isSubmitting = true;
    const payload = {
      decision: ReviewTaskStatus.APPROVED,
      comment: this.reviewForm.value.comment,
    };

    this.apiService
      .post(`/reviews/${this.reviewId}/decision`, payload)
      .pipe(
        takeUntil(this.destroy$),
        finalize(() => (this.isSubmitting = false))
      )
      .subscribe({
        next: () => {
          this.notification.success('Document approved');
          this.router.navigate(['/reviews']);
        },
        error: () => {
          this.notification.error('Failed to submit decision');
        },
      });
  }

  showReject(): void {
    this.showRejectForm = true;
  }

  cancelReject(): void {
    this.showRejectForm = false;
    this.rejectForm.reset();
  }

  reject(): void {
    if (this.rejectForm.invalid || !this.review) return;

    this.isSubmitting = true;
    const payload = {
      decision: ReviewTaskStatus.REJECTED,
      rejectReason: this.rejectForm.value.reason,
      comment: this.rejectForm.value.comment,
    };

    this.apiService
      .post(`/reviews/${this.reviewId}/decision`, payload)
      .pipe(
        takeUntil(this.destroy$),
        finalize(() => (this.isSubmitting = false))
      )
      .subscribe({
        next: () => {
          this.notification.success('Document rejected');
          this.router.navigate(['/reviews']);
        },
        error: () => {
          this.notification.error('Failed to submit decision');
        },
      });
  }

  goBack(): void {
    this.router.navigate(['/reviews']);
  }
}
