# ADR-008: Estrategia de Idempotencia

## Status

Aprovado em 2024-12-11

## Contexto

Eventos no sistema podem ser duplicados devido a retries na publicacao, reprocessamento de filas, ou erros de rede. Processar o mesmo evento duas vezes pode causar duplicacao de dados, multiplas notificacoes ou estados inconsistentes.

## Decisao

Implementar idempotencia baseada em **chave unica** com armazenamento no DynamoDB e TTL automatico.

### Estrategia

- Cada evento/requisicao tem um `idempotencyKey` (UUID)
- Antes de processar: verificar se a chave ja foi processada
- Se processada: retornar resultado anterior (cache)
- Se nao processada: processar e armazenar resultado
- TTL de 24 horas para registros de idempotencia

### Tabela DynamoDB

**Table:** certiflow-idempotency  
**PK:** `idempotencyKey` (String)  
**Attributes:** `result` (JSON), `expiresAt` (TTL)

### Implementacao

```java
public <T> T processOnce(String key, Supplier<T> supplier) {
    Optional<IdempotencyRecord> existing = store.find(key);
    if (existing.isPresent() && !existing.get().isExpired()) {
        throw new IdempotencyConflictException(key, existing.get().result());
    }
    T result = supplier.get();
    store.save(key, IdempotencyRecord.success(key, result, ttl));
    return result;
}
```

## Consequencias

**Positivas:**
- Zero duplicacao de processamento
- Cache de resultados para eventuais retries
- TTL automatico sem cleanup manual
- Baixa latencia (GetItem no DynamoDB)

**Negativas:**
- Custo adicional de DynamoDB (write por evento)
- Possibilidade de conflito de chave (chave UUID)
- Necessidade de propagar idempotencyKey em todos os eventos

## Alternativas Consideradas

1. **Idempotencia no banco (conditional write):** Funciona, mas sem cache de resultado
2. **Redis:** Mais rapido, mas servico adicional para gerenciar
3. **Cliente-side:** Nao resolve duplicacao na rede

## Referencias

- https://aws.amazon.com/builders-library/making-retries-safe-with-idempotent-APIs/
