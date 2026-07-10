export interface DashboardSummary {
  totalSuppliers: number;
  compliantSuppliers: number;
  warningSuppliers: number;
  blockedSuppliers: number;
  pendingDocuments: number;
  expiringDocuments: number;
  expiredDocuments: number;
  pendingReviews: number;
  overdueReviews: number;
  quotaUsage: number;
  periodStart: string;
  periodEnd: string;
}

export interface ComplianceData {
  category: string;
  compliant: number;
  nonCompliant: number;
  total: number;
  complianceRate: number;
}

export interface ExpirationData {
  month: string;
  expiring: number;
  expired: number;
}

export interface ReviewPerformance {
  reviewer: string;
  completed: number;
  approved: number;
  rejected: number;
  averageTime: number;
}

export interface RecentActivity {
  id: string;
  action: string;
  description: string;
  actorName: string;
  resourceType: string;
  resourceName: string;
  createdAt: string;
}
