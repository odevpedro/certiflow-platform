# Threat Model - CertiFlow

## Metodologia

Este documento segue a abordagem STRIDE para identificacao de ameacas, analise de impacto e definicao de mitigacoes.

## Ameacas

### T-01: Exposicao de Dados entre Tenants

**Descricao:** Um tenant consegue acessar dados de outro tenant devido a falha no isolamento.

**Categoria:** STRIDE - Information Disclosure  
**Impacto:** Alto - Vazamento de dados sensiveis de fornecedores e documentos  
**Probabilidade:** Media

**Mitigacao:**
- PK do DynamoDB sempre prefixada com `TENANT#{tenantId}`
- TenantContext ThreadLocal injetado em todas as operacoes
- Testes de integracao validam isolamento (TenantIsolationIntegrationTest)
- Presigned URLs do S3 incluem tenantId no path
- Revisao de codigo obrigatoria para novas queries

**Residual Risk:** Baixo - Queries manuais no DynamoDB poderiam ignorar o prefixo

---

### T-02: Vazamento de Presigned URL

**Descricao:** Um presigned URL compartilhado permite acesso nao autorizado a documentos no S3.

**Categoria:** STRIDE - Information Disclosure / Elevation of Privilege  
**Impacto:** Alto - Documentos confidenciais expostos  
**Probabilidade:** Media

**Mitigacao:**
- Presigned URL com expiracao curta (15min para upload, 1h para download)
- URLs geradas com escopo minimo (PUT apenas para upload, GET apenas para download)
- Path inclui tenantId para isolamento
- Logs de acesso a objetos no S3
- Validacao de contentType apos upload

**Residual Risk:** Medio - Usuario pode compartilhar URL intencionalmente antes do vencimento

---

### T-03: Adulteracao de Documento

**Descricao:** Um documento e modificado apos aprovacao sem deteccao.

**Categoria:** STRIDE - Tampering  
**Impacto:** Alto - Documento aprovado pode ser substituido por versao falsa  
**Probabilidade:** Baixa

**Mitigacao:**
- Objetos S3 marcados como versionados
- Checksum MD5 calculado no upload e armazenado no DynamoDB
- Objetos aprovados movidos para prefixo `approved/` (S3 copy)
- Bucket com Object Lock para documentos aprovados (governance mode)
- Auditoria registra toda atualizacao de documento

**Residual Risk:** Baixo - Object Lock impede delecao/alteracao mesmo com credenciais comprometidas

---

### T-04: Acesso Nao Autorizado a API

**Descricao:** Usuario sem autenticacao ou com token invalido acessa endpoints da API.

**Categoria:** STRIDE - Spoofing / Elevation of Privilege  
**Impacto:** Alto - Acesso total ao sistema  
**Probabilidade:** Baixa

**Mitigacao:**
- JWT obrigatorio em todos os endpoints (exceto login)
- Validacao de assinatura HMAC-SHA256
- Verificacao de expiracao do token
- Filtro JAX-RS com `@RolesAllowed` para controle de acesso
- Rate limiting por IP e por token

**Residual Risk:** Baixo - Chave JWT comprometida permitiria acesso ate expirar

---

### T-05: Ataques de Injecao

**Descricao:** SQL injection, NoSQL injection, ou command injection atraves de parametros da API.

**Categoria:** STRIDE - Tampering / Information Disclosure  
**Impacto:** Alto - Execucao de codigo ou extracao de dados  
**Probabilidade:** Baixa

**Mitigacao:**
- DynamoDB: uso de ExpressionAttributeValues (nao concatenacao)
- Input validation com Bean Validation (Jakarta Validation)
- Sanitizacao de nomes de arquivo (DocumentValidator)
- JSON serialization com Jackson (nao serializacao manual)
- AWS SDK gerencia parametros de query com seguranca

**Residual Risk:** Baixo - Zero SQL injection (DynamoDB), mas risks em queries complexas

---

### T-06: Negacao de Servico (DoS)

**Descricao:** Ataque de sobrecarga na API ou nos servicos AWS locais.

**Categoria:** STRIDE - Denial of Service  
**Impacto:** Medio - Indisponibilidade da plataforma  
**Probabilidade:** Media

**Mitigacao:**
- DynamoDB em modo PAY_PER_REQUEST (escala automatica)
- S3 escala ilimitado nativamente
- SQS como buffer contra picos de trafego
- Rate limiting por tenant na API
- Lambda com concurrency limit (10 por funcao)
- CloudWatch alarms para deteccao de anomalias

**Residual Risk:** Medio - PAY_PER_REQUEST pode gerar custos elevados sob ataque
Recomendacao: WAF + API Gateway em producao

---

### T-07: Elevacao de Privilegio

**Descricao:** Usuario com role SUPPLIER executa acoes de ADMIN ou ANALYST.

**Categoria:** STRIDE - Elevation of Privilege  
**Impacto:** Alto - Acesso indevido a funcionalidades administrativas  
**Probabilidade:** Baixa

**Mitigacao:**
- `@RolesAllowed` em todos os endpoints
- Verificacao de role no JWT em cada requisicao
- Hierarquia de permissoes: ADMIN > ANALYST > SUPPLIER
- Testes de integracao validam ACL
- Auditoria registra toda acao com role do usuario

**Residual Risk:** Baixo - Erro de configuracao de roles poderia permitir acesso indevido

---

## Matriz de Riscos

| ID | Ameaca | Probabilidade | Impacto | Risco | Prioridade |
|---|---|---|---|---|---|
| T-01 | Exposicao entre tenants | Media | Alto | Alto | P0 |
| T-02 | Vazamento de URL | Media | Alto | Alto | P0 |
| T-03 | Adulteracao de documento | Baixa | Alto | Medio | P1 |
| T-04 | Acesso nao autorizado | Baixa | Alto | Medio | P1 |
| T-05 | Injecao | Baixa | Alto | Medio | P1 |
| T-06 | DoS | Media | Medio | Medio | P2 |
| T-07 | Elevacao de privilegio | Baixa | Alto | Medio | P1 |

## Recomendacoes de Seguranca para Producao

1. **WAF** na frente do API Gateway para protecao contra DoS e injecao
2. **Cognito** em vez de JWT local (MFA, forgot password, threat detection)
3. **AWS Shield** para protecao DDoS
4. **S3 Object Lock** em modo COMPLIANCE para documentos aprovados
5. **CloudTrail** para auditoria de todas as chamadas AWS
6. **KMS** para criptografia de dados em repouso no DynamoDB e S3
7. **Secrets Manager** para credenciais e chaves JWT
8. **VPC** privada para Lambdas com acesso a DynamoDB via VPC Endpoint
9. **GuardDuty** para deteccao de ameacas

## Testes de Seguranca

- Testes de integracao validam isolamento entre tenants
- Testes unitarios validam sanitizacao de inputs
- SAST (SonarQube) no pipeline CI
- Revisao de codigo obrigatoria com checklist de seguranca

## Data Classification

| Nivel | Exemplos | Requisitos |
|---|---|---|
| Publico | Nomes de categorias, documentacao | - |
| Interno | Nomes de fornecedores, status | Autenticacao |
| Confidencial | Documentos, emails, audit logs | Autenticacao + Autorizacao por tenant |
| Restrito | Senhas (hash), chaves JWT, chaves AWS | Criptografia + Acesso restrito |
