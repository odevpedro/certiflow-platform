import { Component, OnDestroy } from '@angular/core';
import { FormBuilder, FormGroup, Validators } from '@angular/forms';
import { MatDialogRef } from '@angular/material/dialog';
import { Subject } from 'rxjs';
import { takeUntil, finalize } from 'rxjs/operators';
import { ApiService } from '../../core/services/api.service';
import { NotificationService } from '../../core/services/notification.service';
import { UserRole } from '../../core/models/user.model';

@Component({
  selector: 'app-user-invite',
  templateUrl: './user-invite.component.html',
  styles: [
    `
      .invite-form { display: flex; flex-direction: column; gap: 16px; min-width: 400px; }
      @media (max-width: 599px) {
        .invite-form { min-width: unset; }
      }
    `,
  ],
})
export class UserInviteComponent implements OnDestroy {
  inviteForm: FormGroup;
  isSubmitting = false;
  userRoles = Object.values(UserRole);

  private destroy$ = new Subject<void>();

  constructor(
    private fb: FormBuilder,
    private apiService: ApiService,
    private notification: NotificationService,
    private dialogRef: MatDialogRef<UserInviteComponent>
  ) {
    this.inviteForm = this.fb.group({
      email: ['', [Validators.required, Validators.email]],
      name: ['', Validators.required],
      role: [UserRole.REVIEWER, Validators.required],
    });
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
  }

  onSubmit(): void {
    if (this.inviteForm.invalid) return;

    this.isSubmitting = true;
    this.apiService
      .post('/users/invite', this.inviteForm.value)
      .pipe(
        takeUntil(this.destroy$),
        finalize(() => (this.isSubmitting = false))
      )
      .subscribe({
        next: () => {
          this.notification.success('Invitation sent successfully');
          this.dialogRef.close(true);
        },
        error: () => {
          this.notification.error('Failed to send invitation');
        },
      });
  }

  onCancel(): void {
    this.dialogRef.close(false);
  }
}
