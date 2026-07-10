# ADR-006: Upload Direto para S3 com Presigned URLs

## Status

Aprovado em 2024-12-20

## Contexto

Documentos enviados por fornecedores precisam ser armazenados com seguranca no Amazon S3. Upload via servidor (proxy) consumiria largura de banda do backend, aumentaria latencia e custos de Lambda.

## Decisao

Utilizar **presigned URLs** para upload direto do frontend para o S3, sem passar pelo backend.

### Fluxo

1. Frontend solicita URL de upload (`GET /api/documents/upload-url`)
2. Backend gera presigned URL (PUT, expiracao 15min) para o S3
3. Frontend faz upload diretamente para o S3 via PUT
4. Frontend confirma upload (`POST /api/documents/confirm`)
5. Backend verifica existencia do objeto e salva metadados

### Seguranca

- URL expira em 15 minutos
- Path inclui tenantId (`{tenantId}/documents/{uuid}.pdf`)
- Validacao de contentType e tamanho no backend apos confirmacao
- Checksum MD5 calculado no upload

## Consequencias

**Positivas:**
- Backend nao processa dados binarios do upload
- Upload paralelo diretamente do frontend
- Baixa latencia (upload direto S3)
- Escalabilidade infinita (S3 gerencia)

**Negativas:**
- URL exposta ao frontend (seguranca por expiracao)
- Necessidade de confirmacao separada
- Possibilidade de upload sem confirmacao (objeto orfao - cleanup job)
- Tamanho limitado a 10MB (single presigned URL)

## Alternativas Consideradas

1. **Upload via backend (multipart):** Alto custo de Lambda, limitado a 6MB
2. **S3 Transfer Acceleration:** Custo adicional, necessario apenas para uploads globais
3. **AWS AppSync com S3 attachment:** Overhead de GraphQL

## Referencias

- https://docs.aws.amazon.com/AmazonS3/latest/userguide/using-presigned-url.html
