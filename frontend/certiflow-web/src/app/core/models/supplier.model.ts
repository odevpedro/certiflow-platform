export interface Supplier {
  id: string;
  tenantId: string;
  name: string;
  documentNumber: string;
  email: string;
  phone: string;
  categoryId: string;
  categoryName: string;
  status: SupplierStatus;
  complianceScore: number;
  createdAt: string;
  updatedAt: string;
  contacts: SupplierContact[];
  addresses: SupplierAddress[];
}

export enum SupplierStatus {
  ACTIVE = 'ACTIVE',
  INACTIVE = 'INACTIVE',
  BLOCKED = 'BLOCKED',
  PENDING = 'PENDING',
  INVITED = 'INVITED',
}

export interface SupplierContact {
  id: string;
  name: string;
  email: string;
  phone: string;
  role: string;
  isPrimary: boolean;
}

export interface SupplierAddress {
  id: string;
  street: string;
  number: string;
  complement?: string;
  neighborhood: string;
  city: string;
  state: string;
  zipCode: string;
  country: string;
  isPrimary: boolean;
}

export interface SupplierCategory {
  id: string;
  tenantId: string;
  name: string;
  description: string;
  active: boolean;
  requiredDocuments: RequiredDocument[];
  createdAt: string;
  updatedAt: string;
}

export interface RequiredDocument {
  id: string;
  name: string;
  description: string;
  mandatory: boolean;
  fileTypes: string[];
  maxFileSize: number;
  validityDays?: number;
  order: number;
}

export interface SupplierCreateRequest {
  name: string;
  documentNumber: string;
  email: string;
  phone: string;
  categoryId: string;
  contacts?: SupplierContact[];
}

export interface SupplierUpdateRequest {
  name?: string;
  email?: string;
  phone?: string;
  categoryId?: string;
  contacts?: SupplierContact[];
}
