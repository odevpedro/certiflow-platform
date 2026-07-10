# ADR-004: Arquitetura Event-Driven com EventBridge e SQS

## Status

Aprovado em 2024-12-22

## Contexto

A plataforma CertiFlow possui multiplos fluxos que precisam reagir a eventos: notificacao de fornecedores, recalculacao de conformidade, envio de emails, registro de auditoria. Chamadas sincronas entre todos esses servicos criariam acoplamento e reduziriam a resiliencia.

## Decisao

Adotar arquitetura **event-driven** utilizando Amazon EventBridge como barramento central de eventos e Amazon SQS como buffer de consumo.

### Topologia

```
Producers -> EventBridge -> Rules -> SQS Queues -> Consumers (Lambda)
```

### Eventos Principais

| Evento | Source | DetailType | Consumidores |
|---|---|---|---|
| TenantCreated | certiflow.admin | TenantCreated | EmailService |
| UserInvited | certiflow.admin | UserInvited | EmailService |
| SupplierCreated | certiflow.supplier | SupplierCreated | AuditLogger |
| DocumentUploaded | certiflow.document | DocumentUploaded | DocumentProcessor |
| DocumentReviewed | certiflow.document | DocumentReviewed | ComplianceEngine, EmailService |
| DocumentExpiring | certiflow.scheduler | DocumentExpiring | EmailService |
| DocumentExpired | certiflow.scheduler | DocumentExpired | ComplianceEngine, EmailService |
| ComplianceChanged | certiflow.compliance | ComplianceChanged | AuditLogger, DashboardUpdater |
| SupplierBlocked | certiflow.supplier | SupplierBlocked | EmailService, AuditLogger |

## Consequencias

**Positivas:**
- Baixo acoplamento entre produtores e consumidores
- Resiliencia: falha em um consumidor nao afeta produtores
- Escalabilidade independente por servico
- Rastreabilidade de eventos (audit trail)
- Capacidade de adicionar novos consumidores sem modificar produtores

**Negativas:**
- Complexidade operacional (monitoramento de filas e DLQ)
- Latencia adicional (evento -> fila -> processamento)
- Dificuldade de debugging distribuido
- Eventual consistency: consumidores veem estado defasado

## Alternativas Consideradas

1. **Chamadas REST diretas:** Acoplamento forte, sem resiliencia
2. **SQS-only:** Sem roteamento baseado em regras
3. **Kafka:** Overhead operacional para o porte do projeto
4. **Spring Cloud Stream:** Acoplamento a framework

## Referencias

- https://docs.aws.amazon.com/eventbridge/latest/userguide/eb-what-is.html
