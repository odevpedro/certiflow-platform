# CertiFlow Platform

Gestao automatizada de conformidade documental para fornecedores.

## Problema

Empresas que precisam gerenciar a documentacao de centenas de fornecedores enfrentam:

- Processo manual de solicitacao e revisao de documentos
- Dificuldade em identificar documentos prestes a vencer
- Falta de visibilidade do status de conformidade dos fornecedores
- Risco de trabalhar com fornecedores com documentacao irregular
- Ausencia de trilha de auditoria confiavel

## Solucao

CertiFlow automatiza o ciclo completo de gestao de conformidade documental:

- Onboarding digital de fornecedores com envio de documentos
- Workflow de revisao e aprovacao de documentos
- Calculo automatico de conformidade por fornecedor
- Monitoramento de vencimento com notificacoes proactiveas
- Bloqueio automatico de fornecedores nao conformes
- Trilha de auditoria completa de todas as acoes

## Arquitetura

### Diagrama de Contexto (C4)

```mermaid
C4Context
  Person(admin, "Administrador", "Gerencia fornecedores, categorias e usuarios")
  Person(analyst, "Analista", "Revisa e aprova documentos")
  Person(supplier, "Fornecedor", "Envia documentos")

  System(certiflow, "CertiFlow Platform", "Gestao de conformidade documental")

  System_Ext(email, "SES", "Disparo de emails")
  System_Ext(browser, "Navegador", "Interface do usuario")

  Rel(admin, certiflow, "Usa", "HTTPS")
  Rel(analyst, certiflow, "Usa", "HTTPS")
  Rel(supplier, certiflow, "Usa", "HTTPS")
  Rel(certiflow, email, "Envia notificacoes", "SES")
  Rel(browser, certiflow, "Serve SPA", "Angular")
```

### Diagrama de Container (C4)

```mermaid
C4Container
  System_Boundary(certiflow, "CertiFlow") {
    Container(spa, "SPA", "Angular 18", "Interface do usuario")
    Container(api, "API", "Quarkus + Lambda", "REST API")
    ContainerDb(dynamo, "DynamoDB", "NoSQL", "Dados da plataforma")
    Container(s3, "S3", "Object Storage", "Documentos dos fornecedores")
    Container(sqs, "SQS", "Message Queue", "Eventos e filas")
    Container(eb, "EventBridge", "Event Bus", "Roteamento de eventos")
    Container(sfn, "Step Functions", "Workflow", "Processamento de documentos")
  }

  Rel(spa, api, "Chamadas REST", "HTTPS")
  Rel(api, dynamo, "CRUD", "DynamoDB API")
  Rel(api, s3, "Upload/Download", "Presigned URLs")
  Rel(api, sqs, "Envia eventos", "SQS API")
  Rel(sqs, eb, "Eventos", "EventBridge")
  Rel(eb, sfn, "Dispara workflow", "EventBridge")
```

### Fluxo de Upload de Documento

```mermaid
sequenceDiagram
  participant F as Fornecedor
  participant SPA as SPA
  participant API as API
  participant S3 as S3
  participant DB as DynamoDB
  participant SQS as SQS

  F->>SPA: Seleciona documento
  SPA->>API: Solicita URL de upload
  API->>S3: Gera presigned URL
  S3-->>API: URL
  API-->>SPA: Retorna URL
  SPA->>S3: Upload direto (PUT)
  S3-->>SPA: 200 OK
  SPA->>API: Confirma upload
  API->>S3: Verifica existencia
  API->>DB: Salva metadados
  API->>SQS: Documento enviado
```

### Fluxo de Aprovacao

```mermaid
sequenceDiagram
  participant A as Analista
  participant SPA as SPA
  participant API as API
  participant DB as DynamoDB
  participant SQS as SQS

  A->>SPA: Abre tarefa de revisao
  SPA->>API: Lista tarefas pendentes
  API->>DB: Query tarefas
  DB-->>API: Tarefas
  API-->>SPA: Lista
  A->>SPA: Aprova documento
  SPA->>API: Submete decisao
  API->>DB: Atualiza status
  API->>DB: Cria auditoria
  API->>SQS: Documento aprovado
  Note over API: Recalcula conformidade
  API->>DB: Atualiza compliance
```

### Fluxo de Vencimento

```mermaid
sequenceDiagram
  participant Scheduler as Scheduler
  participant API as API
  participant DB as DynamoDB
  participant SQS as SQS
  participant SES as SES

  loop Diariamente
    Scheduler->>API: Dispara scan de vencimento
    API->>DB: Busca documentos com data < 60d
    DB-->>API: Documentos
    API->>DB: Atualiza status EXPIRING
    API->>DB: Cria notificacao
    API->>SQS: Notificacao expiracao
    SQS->>API: Processa notificacao
    API->>SES: Email de alerta
    API->>DB: Marca documentos EXPIRED
    API->>DB: Atualiza compliance
    API->>DB: Bloqueia fornecedor se critico
  end
```

### Fluxo de Eventos (Event-Driven)

```mermaid
flowchart LR
  subgraph Producers
    API[REST API]
    SFN[Step Functions]
  end

  subgraph EventBus[EventBridge]
    EB[Event Bus]
    R1[Rule: DocumentUploaded]
    R2[Rule: DocumentApproved]
    R3[Rule: ComplianceChanged]
    R4[Rule: SupplierBlocked]
  end

  subgraph Consumers
    SQS1[Queue: Document Processing]
    SQS2[Queue: Notifications]
    L1[Lambda: Email Service]
    L2[Lambda: Audit Logger]
  end

  API -->|putEvent| EB
  SFN -->|putEvent| EB
  EB --> R1 --> SQS1
  EB --> R2 --> SQS1
  EB --> R3 --> SQS2
  EB --> R4 --> SQS2
  SQS1 --> L1
  SQS2 --> L2
```

### Arquitetura AWS

```mermaid
flowchart TB
  subgraph AWS
    subgraph Compute
      LF1[Lambda: API<br/>Quarkus Native]
      LF2[Lambda: DocumentProcessor]
      LF3[Lambda: EmailSender]
      LF4[Lambda: ExpirationScanner]
      SFN[Step Functions<br/>Document Workflow]
    end

    subgraph Storage
      DDB[(DynamoDB<br/>Single Table)]
      S3B[(S3<br/>Document Bucket)]
    end

    subgraph Messaging
      EB[EventBridge<br/>Event Bus]
      SQS1[SQS<br/>Document Queue]
      SQS2[SQS<br/>Notification Queue]
      SQS3[SQS<br/>DLQ]
    end

    subgraph Frontend
      CF[CloudFront]
      S3W[S3<br/>Web App]
    end

    subgraph Auth
      COG[Cognito<br/>User Pool]
    end

    subgraph Email
      SES[SES]
    end
  end

  CF --> S3W
  CF --> LF1
  COG --> LF1
  LF1 --> DDB
  LF1 --> S3B
  LF1 --> EB
  EB --> SQS1
  EB --> SQS2
  SQS1 --> LF2
  SQS1 --> SQS3
  SQS2 --> LF3
  SQS2 --> SQS3
  LF2 --> SFN
  SFN --> DDB
  LF4 --> DDB
  LF4 --> SQS2
  LF3 --> SES
```

## Tech Stack

| Tecnologia | Versao | Uso |
|---|---|---|
| Java | 21+ | Linguagem principal |
| Quarkus | 3.12+ | Framework backend |
| Quarkus Lambda | 3.12+ | Deploy serverless |
| Angular | 17+ | Frontend SPA |
| DynamoDB | - | Banco NoSQL single-table |
| S3 | - | Storage de documentos |
| SQS | - | Filas de mensagens |
| EventBridge | - | Barramento de eventos |
| Step Functions | - | Workflow de processamento |
| SES | - | Disparo de emails |
| Cognito | - | Autenticacao (local: JWT) |
| LocalStack | 3.0+ | Ambiente local AWS |
| Testcontainers | 1.19+ | Testes de integracao |
| Playwright | 1.48+ | Testes E2E |
| Terraform | 1.6+ | Infra as Code |
| Docker | 24+ | Containers |

## Pre-requisitos

- Java 21+
- Docker 24+ com Docker Compose
- Node.js 20+ e npm
- Angular CLI 18+
- AWS CLI 2.x
- Terraform 1.6+ (para deploy)
- Python 3.11+ (para scripts auxiliares)

## Quick Start

```bash
# Clone o repositorio
git clone https://github.com/your-org/certiflow-platform.git
cd certiflow-platform

# Configure as variaveis de ambiente
cp .env.example .env

# Inicie o ambiente
make bootstrap

# Inicie os servicos locais
make up

# Execute o seed de dados
make seed
```

Acesse http://localhost:4200 e faca login com `admin@certiflow.local` / `certiflow123`.

## Demo Flow

1. Acesse a aplicacao em http://localhost:4200
2. Login como admin (`admin@certiflow.local`)
3. Navegue ate "Categorias" e crie uma categoria (ex: "Servicos de TI")
4. Adicione requisitos documentais a categoria (ex: "Certidao Federal")
5. Navegue ate "Fornecedores" e crie um novo fornecedor
6. Faca logout e login como fornecedor (`fornecedor@certiflow.local`)
7. Veja os documentos pendentes e faca upload
8. Logout e login como analista (`analista@certiflow.local`)
9. Acesse "Tarefas de Revisao" e aprove o documento
10. Logout e login como admin para ver o status de conformidade atualizado

## Seed Users

| Email | Senha | Role |
|---|---|---|
| admin@certiflow.local | certiflow123 | ADMIN |
| analista@certiflow.local | certiflow123 | ANALYST |
| fornecedor@certiflow.local | certiflow123 | SUPPLIER |

## Servicos Rodando Localmente

| Servico | URL |
|---|---|
| Frontend (Angular) | http://localhost:4200 |
| Backend (Quarkus) | http://localhost:8080 |
| LocalStack | http://localhost:4566 |
| DynamoDB Admin | http://localhost:8001 |
| S3 (Minio Console) | http://localhost:9001 |

## LocalStack Services

| Servico | Uso |
|---|---|
| DynamoDB | Banco de dados principal |
| S3 | Storage de documentos |
| SQS | Filas de mensagens |
| EventBridge | Barramento de eventos |
| SES | Disparo de emails (catcher) |
| Lambda | Funcoes serverless |
| Step Functions | Workflows |
| CloudWatch | Logs e metricas |

## Como Testar

```bash
# Todos os testes
make test

# Testes unitarios apenas
make test-unit

# Testes de integracao
make test-integration

# Testes E2E (requer app rodando)
make test-e2e

# Testes de arquitetura
make test-architecture

# Cobertura
make test-coverage
```

## Como Inspecionar

```bash
# Listar filas SQS
make inspect-queues

# Ver emails capturados pelo SES
make inspect-emails

# Ver logs do LocalStack
make inspect-logs

# Ver dados no DynamoDB
make inspect-db
```

## Troubleshooting

| Problema | Causa | Solucao |
|---|---|---|
| Porta 4566 ocupada | Outro servico usa a porta | Pare o servico ou altere a porta no .env |
| LocalStack nao inicia | Docker nao rodando | `docker ps` para verificar |
| Erro 403 no S3 | Credenciais incorretas | Verifique .env com `test`/`test` |
| Tabela DynamoDB nao criada | Seed nao executado | `make seed` |
| SPA nao carrega | npm install pendente | `cd frontend && npm install` |

## Project Structure

```
certiflow-platform/
├── backend/
│   ├── src/main/java/com/certiflow/
│   │   ├── domain/          # Regras de negocio e modelos
│   │   │   ├── model/       # Entidades e enums
│   │   │   ├── service/     # Servicos de dominio
│   │   │   └── exception/   # Excecoes de dominio
│   │   ├── application/     # Casos de uso
│   │   ├── infrastructure/  # Adapters (DynamoDB, S3, SQS)
│   │   └── api/             # REST endpoints
│   └── src/test/
├── frontend/
│   └── certiflow-web/          # Angular 17 SPA
│       ├── src/app/
│       │   ├── core/           # Services, guards, interceptors, models
│       │   ├── shared/         # Shared components, pipes
│       │   ├── auth/           # Login module
│       │   ├── dashboard/      # Dashboard module
│       │   ├── suppliers/      # Supplier CRUD module
│       │   ├── categories/     # Category CRUD module
│       │   ├── documents/      # Document list & upload module
│       │   ├── reviews/        # Review queue & detail module
│       │   ├── audit/          # Audit log module
│       │   ├── users/          # User management module
│       │   ├── plan/           # Plan & usage module
│       │   ├── settings/       # Tenant settings module
│       │   └── supplier-portal/ # Supplier self-service portal
│       ├── environments/
│       └── angular.json
├── infra/
│   └── terraform/
├── tests/
│   ├── unit/               # Testes unitarios (JUnit 5)
│   ├── integration/        # Testes de integracao (Testcontainers)
│   ├── e2e/                # Testes E2E (Playwright)
│   └── architecture/       # Testes de arquitetura (ArchUnit)
├── docs/
│   ├── adr/                # Architecture Decision Records
│   ├── architecture/       # Documentacao de arquitetura detalhada
│   └── security/           # Modelo de ameacas
├── docker-compose.yml
├── Makefile
├── README.md
└── backlog.md
```

## Limitacoes

- Single-region (us-east-1)
- DynamoDB on-demand (pode ser custoso em alta escala)
- Upload limitado a 10MB por documento
- Tipos de documento aceitos: PDF, JPEG, PNG, TIFF
- Autenticacao local JWT por padrao (Cognito opcional)
- Notificacao apenas por email (SMS e push nao implementados)
- Sem suporte a multi-idioma na UI
- Sem dashboards avancados de analytics

## Migrando para AWS

```bash
# Configure as credenciais AWS
aws configure

# Execute o Terraform
cd infra/terraform
terraform init
terraform plan
terraform apply

# Faca deploy da aplicacao
make deploy-aws
```

## Destruindo Ambiente

```bash
# Ambiente local
make down
make clean

# Ambiente AWS
cd infra/terraform
terraform destroy
```
