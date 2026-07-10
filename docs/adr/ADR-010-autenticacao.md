# ADR-010: Estrategia de Autenticacao (JWT Local vs Cognito)

## Status

Aprovado em 2024-12-28

## Contexto

O CertiFlow precisa de autenticacao para tres tipos de usuario (ADMIN, ANALYST, SUPPLIER) com suporte a multi-tenancy. A escolha entre autenticacao local com JWT e Amazon Cognito impacta o desenvolvimento, custo e operacao.

## Decisao

Adotar **JWT local** para desenvolvimento e ambiente local, com **Amazon Cognito** como opcao para producao.

### Implementacao Local

- JWT gerado e validado pelo backend (HMAC-SHA256)
- Claims: `tenantId`, `userId`, `email`, `role`, `exp`
- Validade: 24 horas
- Senhas hasheadas com BCrypt

### Implementacao Producao (Cognito)

- User Pool Cognito para gerenciamento de usuarios
- App Client para autenticacao via OAuth 2.0 / OIDC
- Grupos Cognito para roles (ADMIN, ANALYST, SUPPLIER)
- Token validacao via JWKS endpoint

### Alternancia

```yaml
certiflow:
  auth:
    provider: ${AUTH_PROVIDER:local}  # local | cognito
    issuer: ${AUTH_ISSUER:certiflow}
    secret: ${AUTH_SECRET:change-me}
```

## Consequencias

**Positivas:**
- Desenvolvimento rapido sem dependencia de Cognito
- Testes de integracao sem infraestrutura externa
- Mesmo fluxo de autenticacao (diferenca apenas na validacao)
- Cognito pronto para producao (MFA, forgot password, SCIM)

**Negativas:**
- Duas implementacoes de autenticacao para manter
- JWT local sem refresh token (reauthenticacao a cada 24h)
- Cognito tem custo (primeiros 50k usuarios gratuitos)
- Migracao de usuarios local -> Cognito no deploy

## Alternativas Consideradas

1. **Auth0:** Excelente, mas custo adicional
2. **Keycloak:** Auto-gerenciado, complexidade operacional
3. **Spring Security com JDBC:** Sem suporte a OAuth2 pronto

## Referencias

- https://docs.aws.amazon.com/cognito/latest/developerguide/what-is-amazon-cognito.html
- https://quarkus.io/guides/security-jwt
