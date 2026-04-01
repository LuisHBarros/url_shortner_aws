# Integrations

## AWS Services

### DynamoDB
- **Client:** `DynamoDbEnhancedClient` (SDK v2)
- **Inicialização:** No construtor do `DynamoShortUrlRepository`; SnapStart-safe se inicializado no `<clinit>`
- **Tabela:** `short-urls` — nome via variável de ambiente `DYNAMO_TABLE_NAME`
- **Endpoint local:** Configurável via `AWS_ENDPOINT_URL` para testes locais / Testcontainers

```java
DynamoDbClient ddb = DynamoDbClient.builder()
    .region(Region.of(System.getenv("AWS_REGION")))
    .build();
DynamoDbEnhancedClient enhanced = DynamoDbEnhancedClient.builder()
    .dynamoDbClient(ddb)
    .build();
```

### API Gateway
- **Tipo:** HTTP API (payload format 2.0) — mais barato e menor latência
- **Integração:** Lambda Proxy — handler recebe `APIGatewayProxyRequestEvent`
- **Rotas:**
  - `POST /shorten` → `ShortenHandler`
  - `GET /{code}` → `RedirectHandler`
  - `GET /stats/{code}` → `StatsHandler` (fase 3)

### CloudFront
- **Origin:** API Gateway HTTP endpoint
- **Cache:** Redirect responses cacheados por TTL configurável (padrão 300s)
- **Invalidação:** Não necessária (código gerado é imutável)

### S3 (Fase 3)
- **Uso:** Access logs do CloudFront → S3 → processados pelo `StatsHandler`
- **Formato:** Combined Log Format → parseado no handler

## GitHub Actions

```yaml
on: [push to main]
jobs:
  build:
    - mvn package -DskipTests
  deploy:
    - terraform init
    - terraform apply -auto-approve
```

## Variáveis de Ambiente (Runtime Lambda)

| Variável | Obrigatória | Descrição |
|----------|-------------|-----------|
| `DYNAMO_TABLE_NAME` | Sim | Nome da tabela DynamoDB |
| `AWS_REGION` | Sim (injetada pelo runtime) | Região AWS |
| `BASE_URL` | Sim | URL base para montar shortUrl (ex: `https://s.io`) |
| `AWS_ENDPOINT_URL` | Não | Override para testes locais |
