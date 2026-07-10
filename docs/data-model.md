# Data Model - CertiFlow

## Entity Relationship Diagram

```mermaid
erDiagram
  TENANT ||--o{ USER : possui
  TENANT ||--o{ SUPPLIER : gerencia
  TENANT ||--o{ CATEGORY : define
  TENANT ||--o{ AUDIT_LOG : registra
  TENANT ||--o{ NOTIFICATION : gera
  TENANT ||--o{ QUOTA : configura

  SUPPLIER ||--o{ DOCUMENT : envia
  SUPPLIER ||--o{ COMPLIANCE : possui
  SUPPLIER }o--o{ CATEGORY : classificado_em

  CATEGORY ||--o{ REQUIREMENT : exige

  DOCUMENT ||--o{ REVIEW_TASK : gerada_para
  DOCUMENT }o--|| REQUIREMENT : satisfaz

  REVIEW_TASK }o--|| USER : atribuida_a
```

## Entities

### Tenant

| Campo | Tipo | Constraints | Descricao |
|---|---|---|---|
| id | String (UUID) | PK, required | Identificador unico do tenant |
| name | String | required, unique | Nome da empresa |
| plan | Enum | required | BASIC, PROFESSIONAL, ENTERPRISE |
| status | Enum | required | ACTIVE, SUSPENDED, CANCELLED |
| createdAt | Instant | required | Data de criacao |
| updatedAt | Instant | auto | Data de atualizacao |
| settings | Map<String,String> | opcional | Configuracoes especificas |

### User

| Campo | Tipo | Constraints | Descricao |
|---|---|---|---|
| id | String (UUID) | PK, required | Identificador do usuario |
| tenantId | String | FK, required | Tenant ao qual pertence |
| email | String | required, unique | Email de login |
| passwordHash | String | required | Hash da senha (bcrypt) |
| name | String | required | Nome completo |
| role | Enum | required | ADMIN, ANALYST, SUPPLIER |
| status | Enum | required | ACTIVE, INVITED, DISABLED |
| createdAt | Instant | required | Data de criacao |
| lastLoginAt | Instant | opcional | Ultimo login |

### Supplier

| Campo | Tipo | Constraints | Descricao |
|---|---|---|---|
| id | String (UUID) | PK, required | Identificador do fornecedor |
| tenantId | String | FK, required | Tenant ao qual pertence |
| name | String | required | Nome / razao social |
| email | String | required | Email de contato |
| documentNumber | String | required | CNPJ/CPF |
| categoryId | String | FK | Categoria do fornecedor |
| status | Enum | required | INVITED, ONBOARDING, DOCUMENTS_PENDING, DOCUMENTS_SUBMITTED, UNDER_REVIEW, APPROVED, ACTIVE, BLOCKED, EXPIRED, REJECTED |
| complianceStatus | Enum | required | COMPLIANT, WARNING, NON_COMPLIANT, NOT_EVALUATED |
| compliancePercentage | Decimal | required | Percentual de conformidade |
| createdAt | Instant | required | Data de criacao |
| invitedAt | Instant | opcional | Data do convite |
| blockedAt | Instant | opcional | Data do bloqueio |

### Category

| Campo | Tipo | Constraints | Descricao |
|---|---|---|---|
| id | String (UUID) | PK, required | Identificador da categoria |
| tenantId | String | FK, required | Tenant ao qual pertence |
| name | String | required | Nome da categoria |
| description | String | opcional | Descricao |
| status | Enum | required | ACTIVE, INACTIVE |
| createdAt | Instant | required | Data de criacao |

### Requirement

| Campo | Tipo | Constraints | Descricao |
|---|---|---|---|
| id | String (UUID) | PK, required | Identificador do requisito |
| tenantId | String | FK, required | Tenant ao qual pertence |
| categoryId | String | FK, required | Categoria associada |
| name | String | required | Nome do documento exigido |
| documentType | Enum | required | RG, CNPJ, CERTIFICATE, LICENSE, CONTRACT, OTHER |
| mandatory | Boolean | required, default true | Se o documento e obrigatorio |
| description | String | opcional | Descricao do requisito |
| createdAt | Instant | required | Data de criacao |

### Document

| Campo | Tipo | Constraints | Descricao |
|---|---|---|---|
| id | String (UUID) | PK, required | Identificador do documento |
| tenantId | String | FK, required | Tenant ao qual pertence |
| supplierId | String | FK, required | Fornecedor proprietario |
| requirementId | String | FK | Requisito que este documento satisfaz |
| type | Enum | required | Tipo de documento |
| status | Enum | required | PENDING, UPLOAD_REQUESTED, UPLOADED, UNDER_REVIEW, APPROVED, REJECTED, EXPIRING, EXPIRED |
| contentType | String | required | MIME type (application/pdf, image/jpeg, etc.) |
| fileSizeBytes | Long | required | Tamanho do arquivo |
| originalFilename | String | required | Nome original do arquivo |
| s3Key | String | required | Chave no S3 (tenant/{id}/{uuid}.pdf) |
| checksumMd5 | String | required | MD5 checksum do arquivo |
| uploadedAt | Instant | required | Data de upload |
| expirationDate | LocalDate | opcional | Data de vencimento (se aplicavel) |
| reviewedAt | Instant | opcional | Data da revisao |
| reviewedBy | String | opcional | Email do revisor |
| reviewComment | String | opcional | Comentario da revisao |

### ReviewTask

| Campo | Tipo | Constraints | Descricao |
|---|---|---|---|
| id | String (UUID) | PK, required | Identificador da tarefa |
| tenantId | String | FK, required | Tenant ao qual pertence |
| documentId | String | FK, required | Documento a ser revisado |
| supplierId | String | FK, required | Fornecedor do documento |
| assignedTo | String | required | Email do analista responsavel |
| status | Enum | required | PENDING_REVIEW, IN_REVIEW, APPROVED, REJECTED, CHANGES_REQUESTED, CANCELLED |
| createdAt | Instant | required | Data de criacao |
| completedAt | Instant | opcional | Data de conclusao |
| decision | Enum | opcional | APPROVED, REJECTED, CHANGES_REQUESTED |
| comment | String | opcional | Comentario do revisor |

### Compliance

| Campo | Tipo | Constraints | Descricao |
|---|---|---|---|
| supplierId | String (UUID) | PK, required | Fornecedor |
| tenantId | String | FK, required | Tenant |
| status | Enum | required | COMPLIANT, WARNING, NON_COMPLIANT, NOT_EVALUATED |
| percentage | Decimal | required | 0.0 a 100.0 |
| totalRequirements | Integer | required | Total de requisitos |
| compliantRequirements | Integer | required | Requisitos em conformidade |
| missingRequirements | Integer | required | Requisitos faltantes |
| expiredRequirements | Integer | required | Documentos vencidos |
| calculatedAt | Instant | required | Data do calculo |

### AuditLog

| Campo | Tipo | Constraints | Descricao |
|---|---|---|---|
| id | String (UUID) | PK, required | Identificador do registro |
| tenantId | String | FK, required | Tenant |
| userId | String | FK, required | Usuario que executou a acao |
| userEmail | String | required | Email do usuario |
| action | Enum | required | Tipo de acao |
| targetType | String | required | Tipo do alvo (SUPPLIER, DOCUMENT, etc.) |
| targetId | String | required | ID do alvo |
| details | JSON | required | Detalhes da acao |
| ipAddress | String | required | IP de origem |
| timestamp | Instant | required | Data/hora |

### Notification

| Campo | Tipo | Constraints | Descricao |
|---|---|---|---|
| id | String (UUID) | PK, required | Identificador |
| tenantId | String | FK, required | Tenant |
| userId | String | FK, required | Usuario destinatario |
| type | Enum | required | DOCUMENT_EXPIRING, DOCUMENT_EXPIRED, SUPPLIER_BLOCKED, DOCUMENT_APPROVED, DOCUMENT_REJECTED, REVIEW_ASSIGNED |
| title | String | required | Titulo da notificacao |
| message | String | required | Mensagem |
| read | Boolean | required, default false | Se foi lida |
| createdAt | Instant | required | Data de criacao |
| readAt | Instant | opcional | Data de leitura |

### Quota

| Campo | Tipo | Constraints | Descricao |
|---|---|---|---|
| tenantId | String | PK, required | Tenant |
| metric | Enum | SK, required | SUPPLIER_COUNT, DOCUMENT_COUNT, USER_COUNT, STORAGE_GB, API_CALLS_PER_DAY |
| limit | Long | required | Limite maximo (-1 para ilimitado) |
| currentUsage | Long | required | Uso atual |

## DynamoDB Table Design

### Table: certiflow-main

**Single table design** com entidades separadas por prefixos de chave.

### Primary Key Structure

| Entity | PK Pattern | SK Pattern |
|---|---|---|
| Tenant | TENANT#{tenantId} | PROFILE#{tenantId} |
| User | TENANT#{tenantId} | USER#{userId} |
| Supplier | TENANT#{tenantId} | SUPPLIER#{supplierId} |
| Category | TENANT#{tenantId} | CATEGORY#{categoryId} |
| Requirement | TENANT#{tenantId} | REQUIREMENT#{requirementId} |
| Document | TENANT#{tenantId} | DOCUMENT#{documentId} |
| ReviewTask | TENANT#{tenantId} | REVIEW#{reviewTaskId} |
| Compliance | TENANT#{tenantId} | COMPLIANCE#{supplierId} |
| AuditLog | TENANT#{tenantId} | AUDIT#{timestamp}#{uuid} |
| Notification | TENANT#{tenantId} | NOTIFICATION#{notificationId} |

### Global Secondary Indexes

#### GSI1 - Entity Lookup by Alternate Key

| Key | Value |
|---|---|
| GSI1PK | VARIES (USER#{email}, SUPPLIER#{documentNumber}, etc.) |
| GSI1SK | ENTITY#{id} |

#### GSI2 - Status-based Queries

| Key | Value |
|---|---|
| GSI2PK | STATUS#{entityType}#{status} |
| GSI2SK | ENTITY#{id}#{timestamp} |

## Access Patterns

| # | Access Pattern | PK Expression | SK Expression | Index | Filter | Entity | Complexity |
|---|---|---|---|---|---|---|---|
| 1 | Get tenant profile | TENANT#{id} | PROFILE#{id} | - | - | Tenant | O(1) |
| 2 | List users by tenant | TENANT#{tenantId} | begins_with("USER#") | - | - | User | O(n) |
| 3 | Find user by email | USER#{email} | - | GSI1 | - | User | O(1) |
| 4 | List suppliers by tenant | TENANT#{tenantId} | begins_with("SUPPLIER#") | - | - | Supplier | O(n) |
| 5 | List suppliers by status | STATUS#SUPPLIER#{status} | - | GSI2 | - | Supplier | O(m) |
| 6 | Get supplier with compliance | TENANT#{tenantId} | SUPPLIER#{id} / COMPLIANCE#{id} | - | - | Supplier + Compliance | O(1) |
| 7 | List documents by supplier | SUPPLIER#{supplierId} | begins_with("DOCUMENT#") | GSI1 | - | Document | O(n) |
| 8 | List documents by tenant | TENANT#{tenantId} | begins_with("DOCUMENT#") | - | - | Document | O(n) |
| 9 | List documents by status | TENANT#{tenantId} | begins_with("DOCUMENT#") | - | status = X | Document | O(n) |
| 10 | Find documents expiring within date range | TENANT#{tenantId} | begins_with("DOCUMENT#") | - | expirationDate <= X | Document | O(n) |
| 11 | List review tasks assigned to user | REVIEWER#{email} | begins_with("REVIEW#") | GSI1 | - | ReviewTask | O(n) |
| 12 | List review tasks by tenant | TENANT#{tenantId} | begins_with("REVIEW#") | - | - | ReviewTask | O(n) |
| 13 | List review tasks by status | TENANT#{tenantId} | begins_with("REVIEW#") | - | status = X | ReviewTask | O(n) |
| 14 | Get audit log for tenant | TENANT#{tenantId} | begins_with("AUDIT#") | - | - | AuditLog | O(n) |
| 15 | Get notifications for user | TENANT#{tenantId} | begins_with("NOTIFICATION#{userId}") | - | - | Notification | O(n) |
| 16 | Get unread notifications | TENANT#{tenantId} | begins_with("NOTIFICATION#") | - | read = false | Notification | O(n) |
| 17 | List categories by tenant | TENANT#{tenantId} | begins_with("CATEGORY#") | - | - | Category | O(n) |
| 18 | List requirements by category | TENANT#{tenantId} | begins_with("REQUIREMENT#") | - | categoryId = X | Requirement | O(n) |
| 19 | List all entities for tenant | TENANT#{tenantId} | - | - | - | All | O(n) |
| 20 | Get quota for tenant metric | TENANT#{tenantId} | QUOTA#{metric} | - | - | Quota | O(1) |

## Status Transition Diagrams

### SupplierStatus

```mermaid
stateDiagram-v2
  [*] --> INVITED
  INVITED --> ONBOARDING
  ONBOARDING --> DOCUMENTS_PENDING
  DOCUMENTS_PENDING --> DOCUMENTS_SUBMITTED
  DOCUMENTS_SUBMITTED --> UNDER_REVIEW
  UNDER_REVIEW --> APPROVED
  UNDER_REVIEW --> REJECTED
  APPROVED --> ACTIVE
  ACTIVE --> UNDER_REVIEW
  ACTIVE --> BLOCKED
  ACTIVE --> EXPIRED
  EXPIRED --> ACTIVE
  EXPIRED --> INVITED
  BLOCKED --> INVITED
  REJECTED --> [*]
```

### DocumentStatus

```mermaid
stateDiagram-v2
  [*] --> PENDING
  PENDING --> UPLOAD_REQUESTED
  UPLOAD_REQUESTED --> UPLOADED
  UPLOADED --> UNDER_REVIEW
  UNDER_REVIEW --> APPROVED
  UNDER_REVIEW --> REJECTED
  REJECTED --> UPLOAD_REQUESTED
  APPROVED --> EXPIRING
  APPROVED --> EXPIRED
  EXPIRING --> EXPIRED
  EXPIRED --> UPLOAD_REQUESTED
```

### ReviewTaskStatus

```mermaid
stateDiagram-v2
  [*] --> PENDING_REVIEW
  PENDING_REVIEW --> IN_REVIEW
  PENDING_REVIEW --> CANCELLED
  IN_REVIEW --> APPROVED
  IN_REVIEW --> REJECTED
  IN_REVIEW --> CHANGES_REQUESTED
  CHANGES_REQUESTED --> IN_REVIEW
  CHANGES_REQUESTED --> CANCELLED
  APPROVED --> [*]
  REJECTED --> [*]
  CANCELLED --> [*]

## Frontend TypeScript Models

The following TypeScript interfaces mirror the backend entities for type-safe API communication:

| Interface | Source | Key Fields |
|---|---|---|
| User | `core/models/user.model.ts` | id, email, name, role, permissions, tenantId |
| Tenant | `core/models/tenant.model.ts` | id, name, subscription, usage |
| Subscription | `core/models/tenant.model.ts` | plan, status, startDate, endDate |
| Usage | `core/models/tenant.model.ts` | supplierCount, documentCount, storageUsed, userLimit |
| Plan | `core/models/tenant.model.ts` | code, name, price, maxSuppliers, features |
| Supplier | `core/models/supplier.model.ts` | id, name, documentNumber, status, complianceScore |
| SupplierContact | `core/models/supplier.model.ts` | name, email, phone, role, isPrimary |
| SupplierCategory | `core/models/supplier.model.ts` | id, name, description, requiredDocuments |
| RequiredDocument | `core/models/supplier.model.ts` | name, mandatory, fileTypes, maxFileSize, validityDays |
| SupplierDocument | `core/models/document.model.ts` | id, supplierId, status, currentVersion, expirationDate |
| DocumentVersion | `core/models/document.model.ts` | version, fileKey, fileUrl, fileSize |
| UploadUrlResponse | `core/models/document.model.ts` | uploadUrl, fileKey, documentId |
| ReviewTask | `core/models/review.model.ts` | id, supplierId, documentId, status, priority |
| ReviewDecision | `core/models/review.model.ts` | decision, comment, rejectReason |
| AuditEvent | `core/models/audit.model.ts` | id, eventType, actorName, action, details |
| DashboardSummary | `core/models/dashboard.model.ts` | totalSuppliers, compliantSuppliers, pendingDocuments |
| ComplianceData | `core/models/dashboard.model.ts` | category, compliant, nonCompliant, complianceRate |
| PagedResponse<T> | `core/models/pagination.model.ts` | content, totalElements, totalPages, number, size |
```
