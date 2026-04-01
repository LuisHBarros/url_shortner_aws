# Structure

## Directory Layout

```
url-shortener/
├── pom.xml                          # Parent POM — versões centralizadas
├── .github/
│   └── workflows/
│       └── deploy.yml               # CI: mvn package + terraform apply
├── terraform/
│   ├── main.tf
│   ├── variables.tf
│   └── modules/
│       ├── lambda/                  # Lambda function + IAM role
│       ├── dynamodb/                # Tabela short-urls + índices
│       └── cloudfront/              # Distribution + cache behaviors
├── core/
│   ├── pom.xml
│   └── src/
│       ├── main/java/dev/luisbarros/urlshortener/
│       │   ├── domain/
│       │   │   └── ShortUrl.java
│       │   ├── repository/
│       │   │   ├── ShortUrlRepository.java
│       │   │   └── DynamoShortUrlRepository.java
│       │   └── util/
│       │       └── Base62Encoder.java
│       └── test/java/dev/luisbarros/urlshortener/
│           ├── util/
│           │   └── Base62EncoderTest.java
│           └── repository/
│               └── DynamoShortUrlRepositoryTest.java
├── lambda-shorten/
│   ├── pom.xml
│   └── src/
│       ├── main/java/dev/luisbarros/urlshortener/shorten/
│       │   ├── ShortenHandler.java
│       │   ├── ShortenRequest.java
│       │   └── ShortenResponse.java
│       └── test/java/dev/luisbarros/urlshortener/shorten/
│           └── ShortenHandlerTest.java
├── lambda-redirect/
│   ├── pom.xml
│   └── src/
│       ├── main/java/dev/luisbarros/urlshortener/redirect/
│       │   ├── RedirectHandler.java
│       │   ├── RedirectRequest.java
│       │   └── RedirectResponse.java
│       └── test/java/dev/luisbarros/urlshortener/redirect/
│           └── RedirectHandlerTest.java
└── lambda-stats/                    # Fase 3
    ├── pom.xml
    └── src/main/java/dev/luisbarros/urlshortener/stats/
        └── StatsHandler.java
```

## Artifacts Produzidos pelo Build

| Módulo | Jar | Deploy |
|--------|-----|--------|
| `core` | `core-1.0.0.jar` | Não deployado — dependência interna |
| `lambda-shorten` | `lambda-shorten-1.0.0-shaded.jar` | Lambda `ShortenFunction` |
| `lambda-redirect` | `lambda-redirect-1.0.0-shaded.jar` | Lambda `RedirectFunction` |
| `lambda-stats` | `lambda-stats-1.0.0-shaded.jar` | Lambda `StatsFunction` |
