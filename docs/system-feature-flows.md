# System Feature Flows - CertiFlow

## Tenant Creation Flow

**Trigger:** POST /api/admin/tenants  
**Actors:** Administrador do sistema  
**Steps:**
1. Admin envia dados do tenant (nome, plano, admin email)
2. API valida dados (nome unico, email valido)
3. API cria registro no DynamoDB (PK: TENANT#{id}, SK: PROFILE#{id})
4. API cria usuario admin do tenant
5. API configura cotas default para o tenant
6. API publica evento TenantCreated no EventBridge

**Events Published:** TenantCreated  
**Services Involved:** API, DynamoDB, EventBridge, SQS

## User Invitation Flow

**Trigger:** POST /api/admin/users/invite  
**Actors:** Administrador do tenant  
**Steps:**
1. Admin envia email e role do usuario
2. API valida email e permissoes
3. API cria usuario com status INVITED
4. API gera token de convite (JWT expiracao 48h)
5. API dispara email de convite via SES
6. Usuario clica no link, define senha, ativa conta

**Events Published:** UserInvited, UserActivated  
**Services Involved:** API, DynamoDB, SES, EventBridge

## Supplier Onboarding Flow

**Trigger:** POST /api/suppliers  
**Actors:** Administrador do tenant  
**Steps:**
1. Admin cadastra fornecedor (nome, email, documento, categoria)
2. API valida dados e cria supplier com status INVITED
3. API dispara email de onboarding para o fornecedor
4. Fornecedor acessa link, define senha e acessa portal
5. Status muda para ONBOARDING
6. Fornecedor ve lista de documentos obrigatorios
7. Status muda para DOCUMENTS_PENDING

**Events Published:** SupplierCreated, SupplierInvited, SupplierOnboardingStarted  
**Services Involved:** API, DynamoDB, SES, S3, SQS

## Document Upload and Processing Flow

**Trigger:** Upload de arquivo pelo fornecedor  
**Actors:** Fornecedor, Step Functions  
**Steps:**
1. Fornecedor solicita URL de upload (GET /api/documents/upload-url)
2. API gera presigned URL para S3 (PUT, expiracao 15min)
3. Fornecedor faz upload direto para S3
4. Fornecedor confirma upload (POST /api/documents/confirm)
5. API verifica existencia do objeto no S3
6. API valida tipo e tamanho do arquivo
7. API salva metadados do documento no DynamoDB
8. API publica DocumentUploaded no EventBridge
9. Step Functions inicia workflow de processamento:
   a. Valida conteudo (virus scan, checksum)
   b. Extrai metadados
   c. Atualiza status para UPLOADED
   d. Cria tarefa de revisao para analistas
   e. Atualiza status do supplier para DOCUMENTS_SUBMITTED

**Events Published:** DocumentUploaded, DocumentProcessed, DocumentValidationFailed  
**Services Involved:** API, S3, DynamoDB, EventBridge, SQS, Step Functions, Lambda

### Diagrama

```mermaid
sequenceDiagram
  participant F as Fornecedor
  participant SPA as SPA
  participant API as API
  participant S3 as S3
  participant DB as DynamoDB
  participant EB as EventBridge
  participant SFN as Step Functions

  F->>SPA: Seleciona arquivo
  SPA->>API: GET /upload-url
  API->>S3: generatePresignedUrl
  S3-->>API: URL
  API-->>SPA: { uploadUrl, documentId }
  SPA->>S3: PUT file (direct upload)
  S3-->>SPA: 200 OK
  SPA->>API: POST /confirm
  API->>S3: doesObjectExist
  API->>DB: Save document metadata
  API->>EB: DocumentUploaded event
  EB->>SFN: Start execution
  SFN->>DB: Update status UPLOADED
  SFN->>DB: Create review task
```

## Document Review Flow

**Trigger:** Criacao de tarefa de revisao  
**Actors:** Analista, API  
**Steps:**
1. Analista acessa lista de tarefas pendentes
2. API retorna tarefas com status PENDING_REVIEW ou IN_REVIEW
3. Analista seleciona tarefa, visualiza documento
4. Analista decide: APPROVED, REJECTED, ou CHANGES_REQUESTED
5. API atualiza status do documento
6. API registra auditoria
7. API recalcula conformidade do fornecedor
8. API publica evento DocumentReviewed
9. Se REJECTED: fornecedor e notificado e pode reenviar
10. Se APPROVED e todos docs ok: supplier muda para ACTIVE

**Events Published:** DocumentReviewed, ComplianceRecalculated, SupplierStatusChanged  
**Services Involved:** API, DynamoDB, S3, EventBridge, SES

### Diagrama

```mermaid
sequenceDiagram
  participant A as Analista
  participant SPA as SPA
  participant API as API
  participant DB as DynamoDB
  participant EB as EventBridge
  participant SES as SES

  A->>SPA: Lista tarefas pendentes
  SPA->>API: GET /review-tasks
  API->>DB: Query by status
  DB-->>API: Review tasks
  API-->>SPA: Tasks list
  A->>SPA: Open task
  SPA->>API: GET /documents/{id}/download
  API->>S3: Generate presigned URL
  S3-->>API: Download URL
  API-->>SPA: Download URL
  A->>SPA: Approve document
  SPA->>API: POST /review-tasks/{id}/decide
  API->>DB: Update document status
  API->>DB: Create audit log
  API->>DB: Recalculate compliance
  API->>EB: DocumentReviewed event
  EB->>SES: Notify supplier
  API-->>SPA: Decision recorded
```

## Expiration Handling Flow

**Trigger:** Scheduler diario (Lambda cron)  
**Actors:** ExpirationScanner Lambda, API  
**Steps:**
1. ExpirationScanner executa a cada 24h
2. Query DynamoDB por documentos com expirationDate < now + 60d
3. Para cada documento na faixa de 60d: status EXPIRING, cria notificacao
4. Para documentos na faixa de 30d: notificacao urgente + email
5. Para documentos vencidos: status EXPIRED
6. Se documento critico (mandatory) esta EXPIRED e supplier tem status ACTIVE:
   a. Supplier muda para BLOCKED
   b. Compliance muda para NON_COMPLIANT
   c. Notificacao de bloqueio enviada
7. Para suppliers BLOCKED com compliance recuperada: reativacao manual

**Events Published:** DocumentExpiring, DocumentExpired, SupplierBlocked, SupplierReactivated  
**Services Involved:** Lambda (ExpirationScanner), DynamoDB, SQS, SES, EventBridge

### Diagrama

```mermaid
flowchart TD
    START([Schedule: Daily]) --> SCAN[Scan Documents]
    SCAN --> CHECK{Expiration Date}
    CHECK -->|None| SKIP[Skip]
    CHECK -->|> 60 days| SKIP
    CHECK -->|<= 60 days| EXPIRING[Set EXPIRING]
    CHECK -->|<= 30 days| URGENT[Set EXPIRING + Urgent]
    CHECK -->|Past due| EXPIRED[Set EXPIRED]
    EXPIRING --> NOTIFY[Create Notification]
    URGENT --> NOTIFY
    URGENT --> EMAIL[Send Email Alert]
    EXPIRED --> BLOCK{Is Mandatory?}
    BLOCK -->|Yes| BLOCK_SUPPLIER[Block Supplier]
    BLOCK -->|No| NOTIFY2[Notify Supplier]
    BLOCK_SUPPLIER --> RECALC[Recalculate Compliance]
    NOTIFY2 --> RECALC
    RECALC --> SAVE[Save Results]
    SAVE --> END([End])
```

## Compliance Calculation Flow

**Trigger:** Atualizacao de documento (upload, aprovacao, expiracao)  
**Actors:** ComplianceEngine (servico interno)  
**Steps:**
1. Identificar todos os requisitos documentais da categoria do fornecedor
2. Mapear documentos enviados vs requisitos
3. Para cada requisito:
   - Documento aprovado e nao vencido -> COMPLIANT
   - Documento nao enviado -> MISSING
   - Documento vencido -> EXPIRED
   - Documento pendente -> PENDING
   - Documento rejeitado -> PENDING (aguardando reenvio)
4. Calcular percentual: (compliant / total) * 100
5. Determinar status final:
   - 100% compliant -> COMPLIANT
   - 0% compliant com requisitos -> NOT_EVALUATED (sem requisitos)
   - > 0% e < 100% com expired -> WARNING
   - < 100% sem expired -> NON_COMPLIANT
6. Salvar resultado no DynamoDB
7. Publicar evento ComplianceChanged

**Events Published:** ComplianceChanged  
**Services Involved:** API (ComplianceEngine), DynamoDB, EventBridge

## Notification Flow

**Trigger:** Evento no EventBridge  
**Actors:** NotificationService, EmailSender Lambda  
**Steps:**
1. EventBridge recebe evento (ex: DocumentExpiring, SupplierBlocked)
2. Regra roteia para fila de notificacoes
3. NotificationService Lambda processa:
   a. Identifica tipo de notificacao
   b. Busca destinatarios (admin, analistas, fornecedor)
   c. Cria registro de notificacao no DynamoDB
   d. Dispara email via SES (ou registra no catcher local)
4. Notificacoes sao exibidas na UI no painel do usuario
5. Usuario marca como lida (PATCH /api/notifications/{id}/read)

**Events Published:** N/A (consumer)  
**Services Involved:** EventBridge, SQS, Lambda (NotificationService), DynamoDB, SES

## Audit Flow

**Trigger:** Qualquer acao relevante (CRUD, transicoes de estado)  
**Actors:** AuditService (middleware/servico)  
**Steps:**
1. Interceptador registra acao apos execucao bem-sucedida
2. Cria registro de auditoria:
   - tenantId, userId, userEmail
   - action (ex: SUPPLIER_CREATED, DOCUMENT_APPROVED)
   - targetType, targetId
   - detalhes (JSON com diff/valores relevantes)
   - timestamp, IP de origem
3. Salva no DynamoDB (PK: TENANT#{tid}, SK: AUDIT#{timestamp}#{uuid})
4. Auditoria e imutavel (sem delete/update)

**Events Published:** AuditEntryCreated (opcional)  
**Services Involved:** API (AuditService), DynamoDB

## Dashboard Calculation Flow

**Trigger:** Loading da dashboard ou actualizacao periodica  
**Actors:** DashboardService  
**Steps:**
1. Buscar todos os tenants (ou tenant logado)
2. Para cada tenant:
   a. Total de fornecedores (count por tenant)
   b. Fornecedores por status (ACTIVE, BLOCKED, INVITED, etc.)
   c. Fornecedores por compliance (COMPLIANT, WARNING, NON_COMPLIANT)
   d. Documentos pendentes de revisao (count)
   e. Documentos expirando nos proximos 30 dias (count)
   f. Documentos vencidos (count)
3. Agregar resultados e retornar para UI

**Events Published:** Nenhum  
**Services Involved:** API (DashboardService), DynamoDB

## Frontend SPA Architecture Flow

**Trigger:** User loads the Single Page Application  
**Actors:** All users (Admin, Reviewer, Supplier)  
**Steps:**
1. Browser loads Angular SPA from S3/CloudFront
2. Angular bootstrap loads AppModule with CoreModule (singleton services)
3. AuthGuard checks JWT token validity on route changes
4. Lazy-loaded modules are fetched on demand (Dashboard, Suppliers, etc.)
5. ApiService injects Authorization header with Bearer token via AuthInterceptor
6. ErrorInterceptor catches HTTP errors: 401 -> redirect to login, 4xx/5xx -> Snackbar toast
7. Responsive layout uses Angular Material BreakpointObserver to toggle sidebar
8. Permission-based UI: menu items and action buttons hidden based on user permissions
9. Supplier Portal has separate layout (SupplierLayoutComponent) with its own navigation

**Services Involved:** Angular 17, Angular Material, RxJS, JWT-Decode, Reactive Forms

## Frontend State Management Flow

**Trigger:** Any async data operation  
**Actors:** SPA Components  
**Steps:**
1. Component initializes, shows loading spinner via *ngIf/isLoading flag
2. Component calls ApiService (wraps HttpClient) with typed interfaces
3. AuthInterceptor adds Authorization header and X-Correlation-Id
4. Response is mapped to TypeScript interfaces (User, Supplier, Document, etc.)
5. On success: data bound to component template, loading removed
6. On error: ErrorInterceptor handles status codes, NotificationService shows Snackbar
7. Component destroys: Subject-based unsubscribe pattern (takeUntil(destroy$))
8. OnPush change detection used for performance on shared components

**Components:** PageHeader, StatusBadge, ConfirmDialog, EmptyState, FileUpload (drag-and-drop)

## S3 Direct Upload Flow (Frontend)

**Trigger:** User selects files for upload  
**Actors:** Supplier or Admin  
**Steps:**
1. Supplier/Admin navigates to document upload screen
2. FileUploadComponent validates file type and size client-side
3. API is called to get presigned URL (POST /suppliers/{id}/documents/upload-url)
4. File is uploaded directly to S3 via XMLHttpRequest (PUT) with progress tracking
5. On upload complete, API is notified (POST /documents/{docId}/complete)
6. Document status updates are displayed via StatusBadge component
7. Multiple files can be uploaded in sequence with individual progress bars

**Services Involved:** SPA, S3 (presigned URL), API (REST)
