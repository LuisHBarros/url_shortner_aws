# Concerns & Tech Debt

## High Risk

### C-01 — Colisão de Código Base62
- **Risco:** Dois códigos iguais gerados simultaneamente
- **Mitigação:** `SecureRandom` + 3,5T combinações; adicionar `ConditionalExpression` no PutItem futuro

### C-02 — Cold Start Lambda
- **Risco:** DynamoDbClient init (~300ms) em cold starts
- **Mitigação:** SnapStart habilitado; avaliar GraalVM native

## Medium Risk

### C-03 — Validação de URL ausente
- **Risco:** URLs malformadas armazenadas
- **Ação:** Adicionar regex RFC 3986 no `ShortenHandler`

### C-04 — clickCount não-atômico
- **Risco:** Race condition no contador de cliques
- **Ação:** Usar `UpdateItem` com `ADD clickCount 1` (atômico no DynamoDB)

## Low Risk

### C-05 — Sem TTL nas URLs
- **Risco:** Tabela crescendo indefinidamente
- **Ação:** Adicionar atributo `expiresAt` + DynamoDB TTL

### C-06 — Sem autenticação no endpoint /shorten
- **Risco:** Abuso/spam de criação de URLs
- **Ação:** API Key via API Gateway (fase futura)
