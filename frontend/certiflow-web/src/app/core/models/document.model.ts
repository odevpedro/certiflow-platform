export interface SupplierDocument {
  id: string;
  supplierId: string;
  supplierName: string;
  requiredDocumentId: string;
  documentName: string;
  documentType: string;
  fileSize: number;
  fileType: string;
  status: DocumentStatus;
  currentVersion: number;
  expirationDate?: string;
  reviewedBy?: string;
  reviewedAt?: string;
  reviewComment?: string;
  uploadedAt: string;
  updatedAt: string;
  versions: DocumentVersion[];
}

export interface DocumentVersion {
  id: string;
  documentId: string;
  version: number;
  fileKey: string;
  fileUrl: string;
  fileSize: number;
  fileType: string;
  uploadedBy: string;
  uploadedAt: string;
  notes?: string;
}

export enum DocumentStatus {
  PENDING = 'PENDING',
  UPLOADED = 'UPLOADED',
  REVIEWING = 'REVIEWING',
  APPROVED = 'APPROVED',
  REJECTED = 'REJECTED',
  EXPIRED = 'EXPIRED',
  CANCELLED = 'CANCELLED',
}

export interface UploadUrlResponse {
  uploadUrl: string;
  fileKey: string;
  documentId: string;
}

export interface DocumentUploadCompleteRequest {
  documentId: string;
  fileKey: string;
  fileSize: number;
  fileType: string;
}

export interface DocumentReviewRequest {
  decision: ReviewDecision;
  comment?: string;
  rejectReason?: string;
}

export enum ReviewDecision {
  APPROVED = 'APPROVED',
  REJECTED = 'REJECTED',
  REVISION_REQUIRED = 'REVISION_REQUIRED',
}
