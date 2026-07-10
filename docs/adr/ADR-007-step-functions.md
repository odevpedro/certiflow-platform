# ADR-007: Document Processing Workflow com Step Functions

## Status

Aprovado em 2024-12-27

## Contexto

Apos o upload de um documento, multiplas etapas de processamento precisam ser executadas: validacao de virus, extracao de metadados, atualizacao de status, criacao de tarefa de revisao, notificacao ao analista. Orquestrar isso manualmente com Lambdas individuais e frágil e difícil de monitorar.

## Decisao

Utilizar **AWS Step Functions** para orquestrar o workflow de processamento de documentos.

### Workflow

```
UploadConfirmed -> ValidateContent -> ScanVirus -> ExtractMetadata ->
UpdateStatus(Uploaded) -> CreateReviewTask -> NotifyAnalyst -> End
```

### Tratamento de Erros

- Cada etapa tem `Retry` com backoff exponencial (max 3 tentativas)
- Falha em etapa critica: `Catch` com transicao para estado de erro
- Registro de falha no DynamoDB
- Notificacao ao administrador

## Consequencias

**Positivas:**
- Orquestracao visual e monitoravel
- Retry e tratamento de erro configurável
- Historico de execucao (60 dias)
- Integracao nativa com Lambda, SQS, DynamoDB
- Workflow como codigo (Amazon States Language)

**Negativas:**
- Custo por transicao de estado (US$ 0.025/1000)
- Complexidade adicional vs Lambda simples
- Timeout de 1 ano por execucao (nao aplicavel)
- Debugging mais complexo que codigo procedural

## Alternativas Consideradas

1. **SQS + Lambda encadeado:** Dificil de rastrear, sem visibilidade
2. **Saga pattern manual:** Muito codigo boilerplate
3. **Temporal.io:** Overhead operacional

## Referencias

- https://docs.aws.amazon.com/step-functions/latest/dg/welcome.html
