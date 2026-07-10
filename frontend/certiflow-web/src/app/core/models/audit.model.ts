export interface AuditEvent {
  id: string;
  tenantId: string;
  eventType: AuditEventType;
  actorId: string;
  actorName: string;
  actorEmail: string;
  action: string;
  resourceType: string;
  resourceId: string;
  resourceName: string;
  details: any;
  ipAddress: string;
  userAgent: string;
  correlationId: string;
  createdAt: string;
}

export enum AuditEventType {
  USER_LOGIN = 'USER_LOGIN',
  USER_LOGOUT = 'USER_LOGOUT',
  USER_CREATED = 'USER_CREATED',
  USER_UPDATED = 'USER_UPDATED',
  USER_INVITED = 'USER_INVITED',
  SUPPLIER_CREATED = 'SUPPLIER_CREATED',
  SUPPLIER_UPDATED = 'SUPPLIER_UPDATED',
  SUPPLIER_BLOCKED = 'SUPPLIER_BLOCKED',
  SUPPLIER_UNBLOCKED = 'SUPPLIER_UNBLOCKED',
  DOCUMENT_UPLOADED = 'DOCUMENT_UPLOADED',
  DOCUMENT_REVIEWED = 'DOCUMENT_REVIEWED',
  DOCUMENT_EXPIRED = 'DOCUMENT_EXPIRED',
  CATEGORY_CREATED = 'CATEGORY_CREATED',
  CATEGORY_UPDATED = 'CATEGORY_UPDATED',
  CATEGORY_DELETED = 'CATEGORY_DELETED',
  SETTINGS_UPDATED = 'SETTINGS_UPDATED',
  PLAN_CHANGED = 'PLAN_CHANGED',
  SYSTEM_ERROR = 'SYSTEM_ERROR',
}

export interface AuditFilter {
  eventTypes?: AuditEventType[];
  actorId?: string;
  resourceType?: string;
  resourceId?: string;
  startDate?: string;
  endDate?: string;
  search?: string;
  page?: number;
  size?: number;
  sort?: string;
  direction?: 'ASC' | 'DESC';
}
