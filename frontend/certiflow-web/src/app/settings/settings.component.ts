import { Component, OnInit, OnDestroy } from '@angular/core';
import { FormBuilder, FormGroup, Validators } from '@angular/forms';
import { Subject } from 'rxjs';
import { takeUntil, finalize } from 'rxjs/operators';
import { ApiService } from '../core/services/api.service';
import { NotificationService } from '../core/services/notification.service';
import { Tenant } from '../core/models/tenant.model';

@Component({
  selector: 'app-settings',
  templateUrl: './settings.component.html',
  styles: [
    `
      .settings-container { max-width: 700px; margin: 0 auto; }
      .loading-shade { display: flex; justify-content: center; padding: 80px 0; }
      .settings-section { margin-bottom: 24px; }
      .settings-section h3 { font-size: 16px; font-weight: 500; margin: 0 0 16px; }
      .form-row { display: grid; grid-template-columns: 1fr 1fr; gap: 16px; }
      .form-actions { display: flex; justify-content: flex-end; gap: 12px; margin-top: 16px; }
      @media (max-width: 599px) {
        .form-row { grid-template-columns: 1fr; }
      }
    `,
  ],
})
export class SettingsComponent implements OnInit, OnDestroy {
  tenantForm: FormGroup;
  tenant: Tenant | null = null;
  isLoading = true;
  isSubmitting = false;

  private destroy$ = new Subject<void>();

  constructor(
    private fb: FormBuilder,
    private apiService: ApiService,
    private notification: NotificationService
  ) {
    this.tenantForm = this.fb.group({
      name: ['', Validators.required],
      companyName: ['', Validators.required],
      email: ['', [Validators.required, Validators.email]],
      phone: [''],
      cnpj: ['', Validators.required],
    });
  }

  ngOnInit(): void {
    this.loadSettings();
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
  }

  loadSettings(): void {
    this.isLoading = true;
    this.apiService
      .get<Tenant>('/tenants/current')
      .pipe(
        takeUntil(this.destroy$),
        finalize(() => (this.isLoading = false))
      )
      .subscribe({
        next: (data) => {
          this.tenant = data;
          this.tenantForm.patchValue({
            name: data.name,
            companyName: data.companyName,
            email: data.email,
            phone: data.phone,
            cnpj: data.cnpj,
          });
        },
        error: () => {
          this.notification.error('Failed to load settings');
        },
      });
  }

  saveSettings(): void {
    if (this.tenantForm.invalid) return;

    this.isSubmitting = true;
    this.apiService
      .put<Tenant>('/tenants/current', this.tenantForm.value)
      .pipe(
        takeUntil(this.destroy$),
        finalize(() => (this.isSubmitting = false))
      )
      .subscribe({
        next: () => {
          this.notification.success('Settings saved successfully');
        },
        error: () => {
          this.notification.error('Failed to save settings');
        },
      });
  }
}
