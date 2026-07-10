# ADR-009: Quarkus como Framework para Lambda

## Status

Aprovado em 2024-12-01

## Contexto

Precisamos de um framework backend que rode eficientemente em AWS Lambda, com cold start rapido, baixo consumo de memoria e suporte a programacao reativa. O ecossistema Java oferece varias opcoes.

## Decisao

Utilizar **Quarkus 3.12+** com **Quarkus Lambda** para deploy serverless.

### Justificativa

- **Cold start:** Quarkus nativo (GraalVM) inicializa em ms, vs segundos do Spring
- **Memoria:** ~20MB vs ~200MB do Spring Boot
- **Desenvolvimento:** Dev mode com hot reload
- **AWS integracao:** SDK Amazon integrado, extension para Lambda
- **Reativo:** Suporte a Mutiny (programacao reativa)

### Configuracao

- Build: `mvn package -Dnative` (GraalVM native)
- Runtime: `provided.al2023` (Lambda)
- Memory: 512MB
- Timeout: 30s

## Consequencias

**Positivas:**
- Cold start < 200ms (nativo)
- Custo reduzido (Lambda com menos memoria)
- Ecossistema integrado (CDI, RESTEasy, Hibernate Validator)
- Desenvolvimento produtivo (dev mode, live reload)
- Um framework para backend e Lambda

**Negativas:**
- Ecossistema menor que Spring
- Compatibilidade limitada com bibliotecas Java (reflection)
- Build nativo lento (2-5 minutos)
- Debugging limitado em native image

## Alternativas Consideradas

1. **Spring Boot + Spring Cloud Function:** Cold start lento (>2s), memoria alta
2. **Micronaut:** Similar ao Quarkus, mas menos integracoes AWS
3. **AWS Lambda Java Runtime:** Muito baixo nivel, sem framework

## Referencias

- https://quarkus.io/guides/amazon-lambda-http
- https://docs.aws.amazon.com/lambda/latest/dg/java-handler.html
