import { Component, Input, OnInit } from '@angular/core';

@Component({
  selector: 'app-status-badge',
  templateUrl: './status-badge.component.html',
})
export class StatusBadgeComponent implements OnInit {
  @Input() status = '';
  @Input() type: 'supplier' | 'document' | 'review' | 'compliance' = 'supplier';

  badgeClass = '';
  label = '';

  private statusLabels: Record<string, string> = {
    ACTIVE: 'Active',
    INACTIVE: 'Inactive',
    BLOCKED: 'Blocked',
    PENDING: 'Pending',
    INVITED: 'Invited',
    UPLOADED: 'Uploaded',
    REVIEWING: 'Reviewing',
    APPROVED: 'Approved',
    REJECTED: 'Rejected',
    EXPIRED: 'Expired',
    CANCELLED: 'Cancelled',
    IN_REVIEW: 'In Review',
    REVISION_REQUIRED: 'Revision Required',
    COMPLIANT: 'Compliant',
    NON_COMPLIANT: 'Non-Compliant',
    WARNING: 'Warning',
  };

  private badgeClasses: Record<string, string> = {
    ACTIVE: 'status-badge-active',
    INACTIVE: 'status-badge-inactive',
    BLOCKED: 'status-badge-blocked',
    PENDING: 'status-badge-pending',
    INVITED: 'status-badge-pending',
    UPLOADED: 'status-badge-active',
    REVIEWING: 'status-badge-reviewing',
    APPROVED: 'status-badge-approved',
    REJECTED: 'status-badge-rejected',
    EXPIRED: 'status-badge-expired',
    CANCELLED: 'status-badge-inactive',
    IN_REVIEW: 'status-badge-reviewing',
    REVISION_REQUIRED: 'status-badge-pending',
    COMPLIANT: 'status-badge-approved',
    NON_COMPLIANT: 'status-badge-rejected',
    WARNING: 'status-badge-pending',
  };

  ngOnInit(): void {
    this.label = this.statusLabels[this.status] || this.status;
    this.badgeClass = this.badgeClasses[this.status] || 'status-badge-inactive';
  }
}
