# ADR-002: Single-Table Design no DynamoDB

## Status

Aprovado em 2024-12-15

## Contexto

O CertiFlow gerencia multiplas entidades (Tenant, User, Supplier, Document, ReviewTask, etc.) com relacoes complexas. Precisamos de um banco de dados NoSQL que suporte baixa latencia, escalabilidade horizontal e queries variadas.

## Decisao

Adotar DynamoDB com **single-table design**. Todas as entidades sao armazenadas em uma unica tabela (`certiflow-main`) com chaves compostas (PK/SK) e dois Global Secondary Indexes (GSI).

### Estrutura

- **PK:** `ENTITY#{identifier}` (ex: `TENANT#{id}`, `USER#{email}`)
- **SK:** `ENTITY_TYPE#{id}` (ex: `PROFILE#{id}`, `SUPPLIER#{id}`)
- **GSI1:** Lookup por chave alternativa (email, documento)
- **GSI2:** Queries por status

### Access Patterns

Os 20 access patterns principais sao mapeados no documento `docs/architecture/dynamodb-access-patterns.md`.

## Consequencias

**Positivas:**
- Uma unica tabela para gerenciar (backups, escalabilidade, IAM)
- Queries eficientes com chaves compostas
- Baixa latencia (single-digit ms)
- Isolamento de dados por tenant via PK prefix

**Negativas:**
- Complexidade no mapeamento de entidades para chaves
- Necessidade de conhecer todos os access patterns antecipadamente
- Hot partitions possiveis se tenant for muito grande
- Sem joins nativos (agregacao manual)

## Alternativas Consideradas

1. **RDS PostgreSQL:** Relacional, mas nao escala horizontalmente sem sharding manual
2. **Multi-tabela DynamoDB:** Mais complexo, sem vantagem sobre single-table
3. **MongoDB:** Bom para documentos, mas nao nativo AWS

## Referencias

- https://docs.aws.amazon.com/amazondynamodb/latest/developerguide/bp-general-nosql-design.html
- https://www.alexdebrie.com/posts/dynamodb-single-table/
