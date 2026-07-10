export interface Tenant {
  id: string;
  name: string;
  cnpj: string;
  companyName: string;
  email: string;
  phone: string;
  subscription: Subscription;
  usage: Usage;
  active: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface Subscription {
  id: string;
  plan: Plan;
  status: SubscriptionStatus;
  startDate: string;
  endDate: string;
  autoRenew: boolean;
  trialEndDate?: string;
  cancelledAt?: string;
}

export enum SubscriptionStatus {
  ACTIVE = 'ACTIVE',
  TRIAL = 'TRIAL',
  EXPIRED = 'EXPIRED',
  CANCELLED = 'CANCELLED',
  PENDING = 'PENDING',
}

export interface Usage {
  supplierCount: number;
  documentCount: number;
  storageUsed: number;
  storageLimit: number;
  apiCallsUsed: number;
  apiCallsLimit: number;
  userCount: number;
  userLimit: number;
  periodStart: string;
  periodEnd: string;
}

export interface Plan {
  id: string;
  name: string;
  code: string;
  description: string;
  price: number;
  maxSuppliers: number;
  maxDocuments: number;
  maxUsers: number;
  maxStorage: number;
  maxApiCalls: number;
  features: PlanFeature[];
}

export interface PlanFeature {
  code: string;
  name: string;
  description: string;
  enabled: boolean;
}
