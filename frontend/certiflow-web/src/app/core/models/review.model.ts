export interface ReviewTask {
  id: string;
  supplierId: string;
  supplierName: string;
  documentId: string;
  documentName: string;
  documentVersion: number;
  status: ReviewTaskStatus;
  assignedTo?: string;
  assignedToName?: string;
  priority: ReviewPriority;
  dueDate?: string;
  comment?: string;
  createdAt: string;
  updatedAt: string;
  completedAt?: string;
}

export enum ReviewTaskStatus {
  PENDING = 'PENDING',
  IN_REVIEW = 'IN_REVIEW',
  APPROVED = 'APPROVED',
  REJECTED = 'REJECTED',
  REVISION_REQUIRED = 'REVISION_REQUIRED',
  CANCELLED = 'CANCELLED',
}

export enum ReviewPriority {
  LOW = 'LOW',
  MEDIUM = 'MEDIUM',
  HIGH = 'HIGH',
  URGENT = 'URGENT',
}

export interface ReviewDecision {
  decision: ReviewTaskStatus;
  comment?: string;
  rejectReason?: string;
}

export interface ReviewAssignment {
  reviewTaskId: string;
  assigneeId: string;
}

export interface ReviewFilter {
  status?: ReviewTaskStatus;
  assignedTo?: string;
  priority?: ReviewPriority;
  search?: string;
  page?: number;
  size?: number;
}
