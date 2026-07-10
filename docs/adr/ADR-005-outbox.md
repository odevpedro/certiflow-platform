# ADR-005: Outbox Pattern com DynamoDB

## Status

Aprovado em 2024-12-20

## Contexto

O CertiFlow precisa publicar eventos no EventBridge como parte de transacoes que envolvem escrita no DynamoDB. Se a publicacao do evento falhar apos a escrita no banco, o sistema fica inconsistente. Se o evento for publicado antes da escrita, consumidores podem ler estado desatualizado.

## Decisao

Implementar o **Outbox Pattern** utilizando uma tabela DynamoDB como outbox transacional.

### Fluxo

1. Servico escreve dados + evento outbox em uma unica transacao DynamoDB
2. Lambda outbox-processor le a tabela de outbox periodicamente
3. Lambda publica evento no EventBridge
4. Lambda deleta o registro da outbox (ou marca como publicado)

### Transacao Atomica

```java
TransactWriteItem[] items = {
    new TransactWriteItem().withPut(putDados),
    new TransactWriteItem().withPut(putEventoOutbox)
};
dynamoClient.transactWriteItems(items);
```

## Consequencias

**Positivas:**
- Garantia de que evento sera publicado se o dado foi persistido
- Ordem de eventos preservada (por timestamp)
- Recovery automatico em caso de falha
- Auditavel (registros na outbox)

**Negativas:**
- Latencia adicional (pooling a cada 5s)
- Complexidade de implementacao
- Duplicacao de eventos possivel (idempotencia nos consumidores)
- Custo adicional de DynamoDB (escrita extra)

## Alternativas Consideradas

1. **CDC do DynamoDB Streams:** Evento publicado apos stream, mas sem atomicidade
2. **Event publish antes do commit:** Risco de evento orfao
3. **Saga pattern:** Overkill para o cenario

## Referencias

- https://microservices.io/patterns/data/transactional-outbox.html
