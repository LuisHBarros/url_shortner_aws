# URL Shortener — Roadmap

## Milestone 1 — Core MVP (atual)
**Foco:** Shorten + Redirect funcionando localmente e testado

- [x] Estrutura Maven multi-módulo (parent pom)
- [x] `core/` — domínio, repositório, Base62Encoder
- [x] `lambda-shorten/` — handler POST /shorten
- [x] `lambda-redirect/` — handler GET /{code}
- [x] Camada 1 — testes unitários puros (Mockito, sem infra)

## Milestone 2 — Deploy AWS (próximo)
**Foco:** Infra Terraform + CI/CD

- [ ] Terraform: módulos lambda, dynamodb, cloudfront
- [ ] GitHub Actions: build + terraform apply
- [ ] Testes de integração contra DynamoDB Local (Camada 2)
- [ ] SnapStart habilitado nas Lambdas
- [ ] AWS Cognito User Pool setup
- [ ] Lambda Authorizer module
- [ ] user_id field in ShortUrl
- [ ] GSI user-urls-index (manual console)

## Milestone 3 — Stats Lambda
**Foco:** Agregação de cliques via S3

- [ ] `lambda-stats/` — agrega cliques do S3 com Athena/S3 Select
- [ ] API GET /stats/{code}
- [ ] Dashboard básico de métricas (CloudWatch)

## Milestone 4 — Observabilidade & Resiliência
**Foco:** Produção-ready

- [ ] Powertools for Lambda (structured logging, tracing, metrics)
- [ ] Dead Letter Queue para falhas de registro de cliques
- [ ] Alertas CloudWatch

## Feature Backlog

| ID | Feature | Milestone | Priority |
|----|---------|-----------|----------|
| F-01 | POST /shorten — criar URL curta | M1 | High |
| F-02 | GET /{code} — redirecionar | M1 | High |
| F-03 | Base62Encoder 7 chars | M1 | High |
| F-04 | Terraform infra | M2 | High |
| F-05 | CI/CD GitHub Actions | M2 | Medium |
| F-06 | GET /stats/{code} | M3 | Medium |
| F-07 | PowerTools integration | M4 | Low |
| F-08 | AWS Cognito integration | M2 | High |
| F-09 | GET /user/urls (list user URLs) | M3 | Medium |
