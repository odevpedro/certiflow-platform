import { Component, OnInit, OnDestroy } from '@angular/core';
import { FormBuilder, FormGroup, Validators } from '@angular/forms';
import { Subject } from 'rxjs';
import { takeUntil, finalize } from 'rxjs/operators';
import { ApiService } from '../../core/services/api.service';
import { NotificationService } from '../../core/services/notification.service';

@Component({
  selector: 'app-supplier-profile',
  templateUrl: './supplier-profile.component.html',
  styles: [
    `
      .profile-container { max-width: 600px; margin: 0 auto; }
      .loading-shade { display: flex; justify-content: center; padding: 80px 0; }
      .profile-form { display: flex; flex-direction: column; gap: 16px; }
    `,
  ],
})
export class SupplierProfileComponent implements OnInit, OnDestroy {
  profileForm: FormGroup;
  isLoading = true;
  isSubmitting = false;

  private destroy$ = new Subject<void>();

  constructor(
    private fb: FormBuilder,
    private apiService: ApiService,
    private notification: NotificationService
  ) {
    this.profileForm = this.fb.group({
      name: ['', Validators.required],
      email: ['', [Validators.required, Validators.email]],
      phone: [''],
    });
  }

  ngOnInit(): void {
    this.loadProfile();
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
  }

  loadProfile(): void {
    this.isLoading = true;
    this.apiService
      .get<any>('/supplier-portal/profile')
      .pipe(
        takeUntil(this.destroy$),
        finalize(() => (this.isLoading = false))
      )
      .subscribe({
        next: (data) => {
          this.profileForm.patchValue({
            name: data.name,
            email: data.email,
            phone: data.phone || '',
          });
        },
        error: () => {
          this.notification.error('Failed to load profile');
        },
      });
  }

  saveProfile(): void {
    if (this.profileForm.invalid) return;

    this.isSubmitting = true;
    this.apiService
      .put('/supplier-portal/profile', this.profileForm.value)
      .pipe(
        takeUntil(this.destroy$),
        finalize(() => (this.isSubmitting = false))
      )
      .subscribe({
        next: () => {
          this.notification.success('Profile updated');
        },
        error: () => {
          this.notification.error('Failed to update profile');
        },
      });
  }
}
