# Backlog - CertiFlow Platform

## Em andamento

- [ ] Webhooks para integracao com sistemas externos
- [ ] Relatorios exportaveis em PDF/Excel

## Concluidas

- [x] Estrutura inicial do projeto Quarkus + Angular - 2024-12-01
- [x] Modelagem do dominio (Supplier, Document, ReviewTask, Tenant) - 2024-12-03
- [x] Maquina de estados para SupplierStatus - 2024-12-05
- [x] Maquina de estados para DocumentStatus - 2024-12-05
- [x] Maquina de estados para ReviewTaskStatus - 2024-12-05
- [x] Servico de compliance (ComplianceEngine) - 2024-12-07
- [x] Validacao de cotas por tenant (QuotaValidator) - 2024-12-08
- [x] TenantContext com ThreadLocal - 2024-12-08
- [x] Validacao de documentos (DocumentValidator) - 2024-12-10
- [x] Servico de idempotencia (IdempotencyService) - 2024-12-11
- [x] Calculo de expiracao (ExpirationCalculator) - 2024-12-12
- [x] Single-table design no DynamoDB - 2024-12-15
- [x] Repositorio DynamoDB com queries por GSI - 2024-12-17
- [x] Upload direto para S3 com presigned URLs - 2024-12-20
- [x] Integracao com SQS para filas de eventos - 2024-12-22
- [x] Configuracao do EventBridge com regras - 2024-12-23
- [x] Workflow de processamento de documentos com Step Functions - 2024-12-27
- [x] Autenticacao JWT local - 2024-12-28
- [x] CRUD de tenants - 2024-12-30
- [x] CRUD de usuarios - 2024-12-30
- [x] CRUD de fornecedores - 2025-01-02
- [x] CRUD de categorias e requisitos - 2025-01-03
- [x] Upload de documentos via SPA - 2025-01-05
- [x] Workflow de revisao de documentos - 2025-01-08
- [x] Calculo de conformidade - 2025-01-10
- [x] Scan de vencimento e notificacoes - 2025-01-12
- [x] Bloqueio automatico de fornecedores - 2025-01-13
- [x] Trilha de auditoria - 2025-01-15
- [x] Testes unitarios de dominio - 2025-01-20
- [x] Testes de integracao com Testcontainers - 2025-01-25
- [x] Testes E2E com Playwright - 2025-01-28
- [x] Testes de arquitetura com ArchUnit - 2025-01-29
- [x] Ambiente LocalStack para desenvolvimento - 2025-02-01
- [x] Scripts de seed de dados - 2025-02-02
- [x] Documentacao de arquitetura (ADR) - 2025-02-05
- [x] Modelo de ameacas de seguranca - 2025-02-06
- [x] Makefile para comandos do projeto - 2025-02-07
- [x] Pipeline CI/CD basico - 2025-02-10
- [x] Frontend SPA completo (Angular 17) - 2025-07-10
- [x] Dashboard com cards de estatisticas e graficos de conformidade - 2025-07-10
- [x] Upload de multiplos documentos simultaneamente - 2025-07-10
- [x] Supplier portal com dashboard, documentos e profile - 2025-07-10
- [x] Audit log com filtros e detalhes expansivos - 2025-07-10

## Pendentes

- [ ] Implementar notificacao por email real (SES)
- [ ] Upload de documentos via mobile
- [ ] Cache com ElastiCache para leituras frequentes
- [ ] Rate limiting por tenant na API
- [ ] Versionamento de documentos
- [ ] Assinatura digital de documentos
- [ ] Exportacao de dados (GDPR)
- [ ] Deploy automatizado com Terraform
- [ ] Monitoramento com CloudWatch Dashboards
- [ ] Testes de performance (k6)
- [ ] Documentacao de API (OpenAPI/Swagger)
- [ ] CLI para administracao
- [ ] Integracao com sistemas ERP
- [ ] Portal do fornecedor com self-service
- [ ] App mobile (React Native)
- [ ] Suporte a notificacao SMS e push
- [ ] Analytics de conformidade
- [ ] Machine learning para classificacao de documentos
- [ ] Integracao comgov.br para validacao de documentos
- [ ] Suporte a autenticacao Cognito em producao
