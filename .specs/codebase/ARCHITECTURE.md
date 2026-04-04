# Architecture

## Overview

```
Client → CloudFront → API Gateway → [Lambda Authorizer] → Lambda (shorten | redirect | stats)
                                          ↓                           ↓
                                     DynamoDB (ShortUrls table)
                                          ↓ (fase 3)
                                       S3 (click logs)
```

## Fluxo: POST /shorten

```
1. Client  POST /shorten {"url": "https://long.example.com"} + Authorization: Bearer <token>
2. API GW  → CognitoAuthorizer (valida JWT, extrai userId do claim 'sub')
3. API GW  → ShortenHandler.handleRequest(event, ctx) com userId no contexto
4. Handler valida URL
5. Base62Encoder.encode(userId + url) → "aB3xZ9q"
6. ShortUrlRepository.save(ShortUrl)    → DynamoDB PutItem (incluindo userId)
7. Handler retorna {"shortCode": "aB3xZ9q", "shortUrl": "https://s.io/aB3xZ9q"}
```

## Fluxo: GET /{code}

```
1. Client  GET /aB3xZ9q
2. CloudFront cache miss → API GW → RedirectHandler.handleRequest(event, ctx)
3. RedirectHandler extrai {code} do path
4. ShortUrlRepository.findByCode("aB3xZ9q") → DynamoDB GetItem
5. Se não encontrado → 404
6. Handler retorna 301 com Location: <original URL>
7. CloudFront armazena redirect no cache (TTL configurável)
```

## Módulos Maven

```
url-shortener/          (parent — packaging=pom)
├── core/               (packaging=jar — compartilhado)
│   └── domain, repository, util
├── lambda-shorten/     (packaging=jar — uber-jar via shade)
│   └── depende de core
├── lambda-redirect/    (packaging=jar — uber-jar via shade)
│   └── depende de core
├── lambda-authorizer/  (packaging=jar — uber-jar via shade)
│   └── valida JWT Cognito
└── lambda-stats/       (packaging=jar — uber-jar via shade) [fase 3]
    └── depende de core
```

## DynamoDB Schema

**Tabela:** `short-urls`

| Atributo | Tipo | Papel |
|----------|------|-------|
| `code` | String | Partition Key (PK) |
| `originalUrl` | String | URL original |
| `createdAt` | String (ISO-8601) | Timestamp de criação |
| `clickCount` | Number | Contador de cliques |
| `userId` | String | Cognito User ID (sub) - opcional |

**Global Secondary Index:**
- **Nome:** `user-urls-index`
- **PK:** `userId`
- **SK:** `createdAt`
- **Uso:** Listar URLs de um usuário específico

**Padrão de acesso:**
- `GetItem(code)` — redirect (hot path, < 1ms)
- `PutItem(code, url, createdAt, userId)` — shorten
- `UpdateItem(code, clickCount++)` — registro de clique
- `Query(userId)` via GSI — listar URLs por usuário

## Princípios de Design

1. **Dependency Inversion** — Handlers dependem de `ShortUrlRepository` (interface), não da impl DynamoDB
2. **Camadas testáveis** — lógica no handler, infra isolada em `DynamoShortUrlRepository`
3. **Imutabilidade** — `ShortUrl` usa campos final onde possível; exceção: enhanced client precisa de setters
4. **Fail-fast** — validações no início do handler antes de qualquer I/O
