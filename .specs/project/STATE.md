# Project State

## Status: Active — Milestone 1

## Decisions

| ID | Decision | Rationale | Date |
|----|----------|-----------|------|
| D-01 | AWS SDK v2 com DynamoDbEnhancedClient | Mapeamento objeto↔tabela mais simples que SDK v1 | 2025-04 |
| D-02 | Base62 com alfabeto `[0-9A-Za-z]`, 7 chars | ~3,5 trilhões de combinações; colisão improvável | 2025-04 |
| D-03 | Chave primária DynamoDB = código curto | Lookup O(1) por código; URL original em atributo | 2025-04 |
| D-04 | JUnit 5 + Mockito para testes de Camada 1 | Zero dependência de infra; roda em milissegundos | 2025-04 |
| D-05 | Maven multi-módulo com parent pom | Gerenciamento centralizado de versões e deps | 2025-04 |
| D-06 | Jackson para serialização JSON nas Lambdas | Compatível com aws-lambda-java-events | 2025-04 |
| D-07 | Lambda Authorizer para Cognito JWT | Full control para rate limiting e contexto customizado | 2026-04 |
| D-08 | Redirect endpoint sem autenticação | Mantém comportamento atual, acesso público | 2026-04 |
| D-09 | userId field nullable em ShortUrl | Suporta URLs anônimas existentes e futuras | 2026-04 |
| D-10 | GSI user-urls-index para queries por usuário | Permite listar URLs de usuário específico | 2026-04 |
| D-11 | GET /user/urls deferred para lambda-stats | Funcionalidade listagem posterior, código pronto | 2026-04 |

## Blockers

_Nenhum bloqueador no momento._

## Lessons Learned

- `DynamoDbEnhancedClient` requer `@DynamoDbBean` + getters/setters no pojo (não funciona com records imutáveis sem adaptador)
- SnapStart requer que a Lambda não capture estado de rede no init; inicializar DynamoDbClient lazy ou via `@RegisterReflectionForBinding`

## Todos

- [ ] Avaliar uso de GraalVM native image como alternativa ao SnapStart
- [ ] Adicionar validação de URL (regex RFC 3986) no ShortenHandler
- [ ] Considerar TTL automático no DynamoDB para URLs com expiração

## Deferred Ideas

- Multi-tenancy por API key
- Custom alias (ex: `/meu-link`)
- QR code gerado junto com a URL curta
