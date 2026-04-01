# Architecture

## Overview

```
Client → CloudFront → API Gateway → Lambda (shorten | redirect | stats)
                                         ↓
                                    DynamoDB (ShortUrls table)
                                         ↓ (fase 3)
                                      S3 (click logs)
```

## Fluxo: POST /shorten

```
1. Client  POST /shorten {"url": "https://long.example.com"}
2. API GW  → ShortenHandler.handleRequest(event, ctx)
3. Handler valida URL
4. Base62Encoder.encode(random 7 chars) → "aB3xZ9q"
5. ShortUrlRepository.save(ShortUrl)    → DynamoDB PutItem
6. Handler retorna {"shortCode": "aB3xZ9q", "shortUrl": "https://s.io/aB3xZ9q"}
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

**Padrão de acesso:**
- `GetItem(code)` — redirect (hot path, < 1ms)
- `PutItem(code, url, createdAt)` — shorten
- `UpdateItem(code, clickCount++)` — registro de clique

## Princípios de Design

1. **Dependency Inversion** — Handlers dependem de `ShortUrlRepository` (interface), não da impl DynamoDB
2. **Camadas testáveis** — lógica no handler, infra isolada em `DynamoShortUrlRepository`
3. **Imutabilidade** — `ShortUrl` usa campos final onde possível; exceção: enhanced client precisa de setters
4. **Fail-fast** — validações no início do handler antes de qualquer I/O
