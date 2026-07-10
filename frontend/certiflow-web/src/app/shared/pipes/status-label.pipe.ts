import { Pipe, PipeTransform } from '@angular/core';

@Pipe({
  name: 'statusLabel',
})
export class StatusLabelPipe implements PipeTransform {
  private labels: Record<string, string> = {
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
    LOW: 'Low',
    MEDIUM: 'Medium',
    HIGH: 'High',
    URGENT: 'Urgent',
    ADMIN: 'Administrator',
    REVIEWER: 'Reviewer',
    MANAGER: 'Manager',
    SUPPLIER: 'Supplier',
    AUDITOR: 'Auditor',
  };

  transform(value: string): string {
    if (!value) return '';
    return this.labels[value] || value
      .replace(/_/g, ' ')
      .toLowerCase()
      .replace(/\b\w/g, (c) => c.toUpperCase());
  }
}
