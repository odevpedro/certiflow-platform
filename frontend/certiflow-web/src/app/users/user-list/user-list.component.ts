import { Component, OnInit, OnDestroy } from '@angular/core';
import { Subject } from 'rxjs';
import { takeUntil, finalize } from 'rxjs/operators';
import { MatDialog } from '@angular/material/dialog';
import { Router } from '@angular/router';
import { ApiService } from '../../core/services/api.service';
import { NotificationService } from '../../core/services/notification.service';
import { User, UserRole } from '../../core/models/user.model';
import { ConfirmDialogComponent } from '../../shared/components/confirm-dialog/confirm-dialog.component';
import { UserInviteComponent } from '../user-invite/user-invite.component';

@Component({
  selector: 'app-user-list',
  templateUrl: './user-list.component.html',
  styles: [
    `
      .loading-shade { display: flex; justify-content: center; padding: 24px; }
      .user-name { font-weight: 500; }
      .user-email { font-size: 12px; color: rgba(0,0,0,0.54); }
      .mat-mdc-row:hover { background: rgba(0, 0, 0, 0.04); }
      .filters-row { display: flex; gap: 16px; align-items: flex-start; flex-wrap: wrap; margin-bottom: 16px; }
      .filter-field { min-width: 200px; }
    `,
  ],
})
export class UserListComponent implements OnInit, OnDestroy {
  users: User[] = [];
  isLoading = false;
  displayedColumns: string[] = ['name', 'email', 'role', 'active', 'createdAt', 'actions'];

  userRoles = Object.values(UserRole);

  private destroy$ = new Subject<void>();

  constructor(
    private apiService: ApiService,
    private notification: NotificationService,
    private dialog: MatDialog,
    private router: Router
  ) {}

  ngOnInit(): void {
    this.loadUsers();
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
  }

  loadUsers(): void {
    this.isLoading = true;
    this.apiService
      .get<User[]>('/users')
      .pipe(
        takeUntil(this.destroy$),
        finalize(() => (this.isLoading = false))
      )
      .subscribe({
        next: (data) => {
          this.users = data;
        },
        error: () => {
          this.notification.error('Failed to load users');
        },
      });
  }

  openInviteDialog(): void {
    const dialogRef = this.dialog.open(UserInviteComponent, {
      width: '500px',
    });

    dialogRef.afterClosed().pipe(takeUntil(this.destroy$)).subscribe((result) => {
      if (result) {
        this.loadUsers();
      }
    });
  }

  toggleActive(user: User): void {
    const action = user.active ? 'deactivate' : 'activate';

    const dialogRef = this.dialog.open(ConfirmDialogComponent, {
      width: '400px',
      data: {
        title: `${action === 'activate' ? 'Activate' : 'Deactivate'} User`,
        message: `Are you sure you want to ${action} ${user.name}?`,
        confirmText: action === 'activate' ? 'Activate' : 'Deactivate',
        confirmColor: action === 'activate' ? 'primary' : 'warn',
        icon: action === 'activate' ? 'check_circle' : 'block',
      },
    });

    dialogRef.afterClosed().pipe(takeUntil(this.destroy$)).subscribe((result) => {
      if (result) {
        this.apiService
          .patch<User>(`/users/${user.id}`, { active: !user.active })
          .pipe(takeUntil(this.destroy$))
          .subscribe({
            next: () => {
              this.notification.success(`User ${action}d successfully`);
              this.loadUsers();
            },
            error: () => {
              this.notification.error(`Failed to ${action} user`);
            },
          });
      }
    });
  }

  updateRole(user: User, role: UserRole): void {
    this.apiService
      .patch<User>(`/users/${user.id}`, { role })
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: () => {
          this.notification.success('User role updated');
          this.loadUsers();
        },
        error: () => {
          this.notification.error('Failed to update role');
        },
      });
  }
}
