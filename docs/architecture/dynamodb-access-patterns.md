# DynamoDB Access Patterns - CertiFlow

## Table Overview

**Table Name:** certiflow-main  
**Billing Mode:** PAY_PER_REQUEST  
**Region:** us-east-1

### Primary Key

| Key | Type | Description |
|---|---|---|
| PK (HASH) | String | Partition key: ENTITY#{identifier} |
| SK (RANGE) | String | Sort key: ENTITY_TYPE#{id} |

### GSIs

| Index | PK | SK | Projection |
|---|---|---|---|
| GSI1 | Alternate entity lookup key | ENTITY#{id} | ALL |
| GSI2 | STATUS#{entityType}#{status} | ENTITY#{id}#{timestamp} | ALL |

## Access Pattern Catalog

### AP-1: Get Tenant Profile

| Property | Value |
|---|---|
| **Description** | Recupera perfil do tenant por ID |
| **PK expression** | `TENANT#{tenantId}` |
| **SK expression** | `PROFILE#{tenantId}` |
| **GSI used** | (table) |
| **Filter expression** | - |
| **Entity returned** | Tenant |
| **Pagination** | N/A |
| **Expected complexity** | O(1) - GetItem |
| **Called by** | Auth filter, AdminService, Dashboard |

### AP-2: List Users by Tenant

| Property | Value |
|---|---|
| **Description** | Lista todos os usuarios de um tenant |
| **PK expression** | `TENANT#{tenantId}` |
| **SK expression** | `begins_with(SK, "USER#")` |
| **GSI used** | (table) |
| **Filter expression** | - |
| **Entity returned** | List<User> |
| **Pagination** | DynamoDB pagination (limit 50) |
| **Expected complexity** | O(n) - Query by PK |
| **Called by** | UserService, AdminController |

### AP-3: Find User by Email

| Property | Value |
|---|---|
| **Description** | Busca usuario pelo email (login, convite) |
| **PK expression** | `USER#{email}` |
| **SK expression** | - |
| **GSI used** | GSI1 |
| **Filter expression** | - |
| **Entity returned** | User |
| **Pagination** | N/A |
| **Expected complexity** | O(1) - Query by GSI1PK |
| **Called by** | AuthService, UserService |

### AP-4: List Suppliers by Tenant

| Property | Value |
|---|---|
| **Description** | Lista fornecedores de um tenant |
| **PK expression** | `TENANT#{tenantId}` |
| **SK expression** | `begins_with(SK, "SUPPLIER#")` |
| **GSI used** | (table) |
| **Filter expression** | - |
| **Entity returned** | List<Supplier> |
| **Pagination** | DynamoDB pagination (limit 50) |
| **Expected complexity** | O(n) - Query by PK |
| **Called by** | SupplierService, DashboardService |

### AP-5: List Suppliers by Status

| Property | Value |
|---|---|
| **Description** | Filtra fornecedores por status (ex: BLOCKED) |
| **PK expression** | `STATUS#SUPPLIER#{status}` |
| **SK expression** | - |
| **GSI used** | GSI2 |
| **Filter expression** | - |
| **Entity returned** | List<Supplier> |
| **Pagination** | DynamoDB pagination (limit 100) |
| **Expected complexity** | O(m) - Query by GSI2PK |
| **Called by** | DashboardService, NotificationService |

### AP-6: Get Supplier with Compliance

| Property | Value |
|---|---|
| **Description** | Recupera supplier + compliance em uma operacao (batch) |
| **PK expression** | `TENANT#{tenantId}` |
| **SK expression** | `SUPPLIER#{id}` e `COMPLIANCE#{id}` |
| **GSI used** | (table) |
| **Filter expression** | - |
| **Entity returned** | Supplier + Compliance |
| **Pagination** | N/A |
| **Expected complexity** | O(1) - BatchGetItem |
| **Called by** | SupplierController, ComplianceService |

### AP-7: List Documents by Supplier

| Property | Value |
|---|---|
| **Description** | Lista documentos de um fornecedor especifico |
| **PK expression** | `SUPPLIER#{supplierId}` |
| **SK expression** | `begins_with(SK, "DOCUMENT#")` |
| **GSI used** | GSI1 |
| **Filter expression** | - |
| **Entity returned** | List<Document> |
| **Pagination** | DynamoDB pagination (limit 50) |
| **Expected complexity** | O(n) - Query by GSI1PK |
| **Called by** | DocumentService, SupplierPortalController |

### AP-8: List Documents by Tenant

| Property | Value |
|---|---|
| **Description** | Lista todos os documentos de um tenant |
| **PK expression** | `TENANT#{tenantId}` |
| **SK expression** | `begins_with(SK, "DOCUMENT#")` |
| **GSI used** | (table) |
| **Filter expression** | - |
| **Entity returned** | List<Document> |
| **Pagination** | DynamoDB pagination (limit 50) |
| **Expected complexity** | O(n) - Query by PK |
| **Called by** | DocumentService, AdminController |

### AP-9: List Documents by Status

| Property | Value |
|---|---|
| **Description** | Filtra documentos por status (ex: PENDING_REVIEW) |
| **PK expression** | `TENANT#{tenantId}` |
| **SK expression** | `begins_with(SK, "DOCUMENT#")` |
| **GSI used** | (table) |
| **Filter expression** | `#status = :status` |
| **Entity returned** | List<Document> |
| **Pagination** | DynamoDB pagination (limit 50) |
| **Expected complexity** | O(n) - Query with filter |
| **Called by** | ReviewService, DashboardService |

### AP-10: Find Documents Expiring Within Date Range

| Property | Value |
|---|---|
| **Description** | Scan de vencimento (ExpirationScanner) |
| **PK expression** | `TENANT#{tenantId}` |
| **SK expression** | `begins_with(SK, "DOCUMENT#")` |
| **GSI used** | (table) |
| **Filter expression** | `expirationDate <= :date AND #status = :approved` |
| **Entity returned** | List<Document> |
| **Pagination** | DynamoDB pagination (scan all) |
| **Expected complexity** | O(n) - Scan with filter |
| **Called by** | ExpirationScanner Lambda |

### AP-11: List Review Tasks Assigned to User

| Property | Value |
|---|---|
| **Description** | Tarefas de revisao atribuidas a um analista |
| **PK expression** | `REVIEWER#{email}` |
| **SK expression** | `begins_with(SK, "REVIEW#")` |
| **GSI used** | GSI1 |
| **Filter expression** | - |
| **Entity returned** | List<ReviewTask> |
| **Pagination** | DynamoDB pagination (limit 50) |
| **Expected complexity** | O(n) - Query by GSI1PK |
| **Called by** | ReviewService, AnalystController |

### AP-12: List Review Tasks by Tenant

| Property | Value |
|---|---|
| **Description** | Todas as tarefas de revisao de um tenant |
| **PK expression** | `TENANT#{tenantId}` |
| **SK expression** | `begins_with(SK, "REVIEW#")` |
| **GSI used** | (table) |
| **Filter expression** | - |
| **Entity returned** | List<ReviewTask> |
| **Pagination** | DynamoDB pagination (limit 50) |
| **Expected complexity** | O(n) - Query by PK |
| **Called by** | AdminController, DashboardService |

### AP-13: List Review Tasks by Status

| Property | Value |
|---|---|
| **Description** | Tarefas filtradas por status (ex: PENDING_REVIEW) |
| **PK expression** | `TENANT#{tenantId}` |
| **SK expression** | `begins_with(SK, "REVIEW#")` |
| **GSI used** | (table) |
| **Filter expression** | `#status = :status` |
| **Entity returned** | List<ReviewTask> |
| **Pagination** | DynamoDB pagination (limit 50) |
| **Expected complexity** | O(n) - Query with filter |
| **Called by** | ReviewService |

### AP-14: Get Audit Log for Tenant

| Property | Value |
|---|---|
| **Description** | Recupera registros de auditoria de um tenant |
| **PK expression** | `TENANT#{tenantId}` |
| **SK expression** | `begins_with(SK, "AUDIT#")` |
| **GSI used** | (table) |
| **Filter expression** | - |
| **Entity returned** | List<AuditLog> |
| **Pagination** | DynamoDB pagination (limit 100) |
| **Expected complexity** | O(n) - Query by PK |
| **Called by** | AuditController |

### AP-15: Get Notifications for User

| Property | Value |
|---|---|
| **Description** | Notificacoes de um usuario especifico |
| **PK expression** | `TENANT#{tenantId}` |
| **SK expression** | `begins_with(SK, "NOTIFICATION#{userId}")` |
| **GSI used** | (table) |
| **Filter expression** | - |
| **Entity returned** | List<Notification> |
| **Pagination** | DynamoDB pagination (limit 50) |
| **Expected complexity** | O(n) - Query by PK |
| **Called by** | NotificationService |

### AP-16: Get Unread Notifications

| Property | Value |
|---|---|
| **Description** | Notificacoes nao lidas de um usuario |
| **PK expression** | `TENANT#{tenantId}` |
| **SK expression** | `begins_with(SK, "NOTIFICATION#")` |
| **GSI used** | (table) |
| **Filter expression** | `#read = :false` |
| **Entity returned** | List<Notification> |
| **Pagination** | DynamoDB pagination (limit 20) |
| **Expected complexity** | O(n) - Query with filter |
| **Called by** | NotificationService, HeaderComponent |

### AP-17: List Categories by Tenant

| Property | Value |
|---|---|
| **Description** | Categorias de fornecedor de um tenant |
| **PK expression** | `TENANT#{tenantId}` |
| **SK expression** | `begins_with(SK, "CATEGORY#")` |
| **GSI used** | (table) |
| **Filter expression** | - |
| **Entity returned** | List<Category> |
| **Pagination** | DynamoDB pagination (limit 50) |
| **Expected complexity** | O(n) - Query by PK |
| **Called by** | CategoryService |

### AP-18: List Requirements by Category

| Property | Value |
|---|---|
| **Description** | Requisitos documentais de uma categoria |
| **PK expression** | `TENANT#{tenantId}` |
| **SK expression** | `begins_with(SK, "REQUIREMENT#")` |
| **GSI used** | (table) |
| **Filter expression** | `categoryId = :categoryId` |
| **Entity returned** | List<Requirement> |
| **Pagination** | DynamoDB pagination (limit 50) |
| **Expected complexity** | O(n) - Query with filter |
| **Called by** | RequirementService, ComplianceEngine |

### AP-19: List All Entities for Tenant

| Property | Value |
|---|---|
| **Description** | Todos os dados de um tenant (para export/debug) |
| **PK expression** | `TENANT#{tenantId}` |
| **SK expression** | - |
| **GSI used** | (table) |
| **Filter expression** | - |
| **Entity returned** | List<Entity> |
| **Pagination** | DynamoDB pagination (limit 100) |
| **Expected complexity** | O(n) - Query by PK |
| **Called by** | AdminService, DataExportService |

### AP-20: Get Quota for Tenant Metric

| Property | Value |
|---|---|
| **Description** | Recupera cota de uma metrica especifica |
| **PK expression** | `TENANT#{tenantId}` |
| **SK expression** | `QUOTA#{metric}` |
| **GSI used** | (table) |
| **Filter expression** | - |
| **Entity returned** | Quota |
| **Pagination** | N/A |
| **Expected complexity** | O(1) - GetItem |
| **Called by** | QuotaValidator |

## Optimistic Locking

Entities with versioning requirements (Tenant, Supplier, Document) use a `version` attribute (Number). Updates use ConditionExpression:

```
attribute_exists(PK) AND version = :expectedVersion
```

On ConditionalCheckFailedException, the caller must re-read and retry.

## TTL (Time to Live)

- **Idempotency records:** TTL = 24 hours (attribute: `ttl`)
- **Notifications older than 90 days:** TTL = 90 days (attribute: `ttl`)
- **Temporary presigned URL records:** TTL = 15 minutes (attribute: `ttl`)

## Data Consistency

All reads use `consistent: true` for critical operations (tenant config, quotas, auth) and `eventual` for read-heavy queries (dashboards, reports).
