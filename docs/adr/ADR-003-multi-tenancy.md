# ADR-003: Multi-Tenancy via Row-Level TenantId

## Status

Aprovado em 2024-12-08

## Contexto

O CertiFlow atende multiplas empresas (tenants) simultaneamente. Cada tenant deve ter isolamento completo dos dados, sem risco de um tenant acessar dados de outro. Precisamos de uma estrategia de multi-tenancy que seja viavel no DynamoDB.

## Decisao

Adotar multi-tenancy **row-level** (por registro) usando `tenantId` como prefixo da chave primaria. O `TenantContext` (ThreadLocal) garante que o tenant correto seja injetado em todas as operacoes.

### Estrutura

```
PK = "TENANT#{tenantId}"
SK = "ENTITY_TYPE#{entityId}"
```

Todas as queries sao filtradas por tenant atraves do PK. Nenhuma entidade pode ser acessada sem especificar o tenantId.

### Implementacao

- `TenantContext` armazena o tenant atual em `ThreadLocal`
- Filtro JAX-RS extrai tenant do token JWT e seta no contexto
- Repositorios DynamoDB usam o tenantId do contexto para construir chaves
- Presigned URLs do S3 incluem tenantId no prefixo do path

## Consequencias

**Positivas:**
- Isolamento forte por design (PK comeca com tenantId)
- Sem risco de erro de query entre tenants
- Facil de auditar (tenantId em todos os registros)
- Suporta milhares de tenants sem degradacao

**Negativas:**
- ThreadLocal precisa de atencao em async (reativo)
- Complexidade em queries entre tenants (admin)
- Backup e restore inclui dados de todos os tenants

## Alternativas Consideradas

1. **Database-per-tenant:** Inviavel no DynamoDB (tabela por tenant)
2. **Schema-per-tenant:** Inviavel em NoSQL
3. **Coluna tenantId com filtro:** Risco de esquecer o filtro no WHERE

## Referencias

- https://docs.aws.amazon.com/wellarchitected/latest/finops-infrastructure/row-level-security.html
