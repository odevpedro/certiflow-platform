# ADR-001: Uso do LocalStack para Desenvolvimento Local

## Status

Aprovado em 2025-02-01

## Contexto

O CertiFlow e uma aplicacao nativa AWS que utiliza DynamoDB, S3, SQS, EventBridge, SES, Lambda e Step Functions. Desenvolver e testar localmente contra servicos AWS reais e inviavel devido a custos, latencia e dependencia de internet.

## Decisao

Utilizar LocalStack como ambiente de desenvolvimento local. O LocalStack emula os servicos AWS em um container Docker, permitindo desenvolver e testar localmente sem conexao com a AWS.

### Configuracao

- Imagem: `localstack/localstack:3.0`
- Porta: `:4566` (endpoint unico)
- Modo: `SERVICES` com DynamoDB, S3, SQS, EventBridge, SES, Lambda, IAM, CloudWatch, StepFunctions
- Credenciais: `test`/`test` (mock)
- Regiao: `us-east-1`

### Clientes AWS

Todos os clientes AWS no codigo de infraestrutura sao configurados via `EndpointConfiguration` e `StaticCredentialsProvider`, permitindo trocar o endpoint via variavel de ambiente (`LOCALSTACK_ENDPOINT`).

## Consequencias

**Positivas:**
- Desenvolvimento offline completo
- Testes de integracao deterministicos com Testcontainers
- Custos zero de AWS durante desenvolvimento
- Ciclo rapido de desenvolvimento (sem deploy para AWS)
- Mesmo codigo de infraestrutura funciona em producao (troca apenas o endpoint)

**Negativas:**
- Alguns servicos tem comportamento ligeiramente diferente do AWS real
- Performance limitada ao hardware local
- Nao suporta 100% das features AWS (ex: alguns tipos de eventos)
- Consumo de memoria do container (2-4GB RAM)

## Alternativas Consideradas

1. **AWS Free Tier:** Limitado, nao permite Step Functions nem EventBridge gratuitamente
2. **Docker Compose com emuladores individuais:** Mais complexo, difficult manutencao
3. **Serverless Framework Offline:** Focado em API Gateway/Lambda, nao cobre todos os servicos

## Referencias

- https://docs.localstack.cloud/
- Testcontainers: https://testcontainers.com/modules/localstack/
