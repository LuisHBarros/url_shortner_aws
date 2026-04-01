# URL Shortener — Project Vision

## Overview

Serverless URL shortener built on AWS Lambda + DynamoDB + CloudFront.
Encurta URLs longas em códigos Base62 de 7 caracteres, rastreia cliques e expõe estatísticas agregadas.

## Goals

- **G1** Encurtar URLs longas com código único de 7 chars (Base62)
- **G2** Redirecionar requisições pelo código curto com latência < 100ms (p99)
- **G3** Registrar cada clique (timestamp, IP, user-agent) para estatísticas
- **G4** Expor agregação de cliques via lambda-stats
- **G5** Zero servidores — 100% serverless (Lambda + DynamoDB + CloudFront)
- **G6** Infraestrutura versionada com Terraform, deploy via GitHub Actions

## Non-Goals

- Autenticação de usuários (fase futura)
- UI web (fase futura)
- Custom domains por usuário

## Constraints

- Runtime: Java 21 (AWS Lambda SnapStart compatível)
- Persistência: DynamoDB single-table, chave = código curto
- Build: Maven multi-módulo (parent pom)
- SDK: AWS SDK for Java v2
- Testes: JUnit 5 + Mockito (sem infraestrutura na Camada 1)

## Success Metrics

| Métrica | Alvo |
|---------|------|
| Cobertura de testes (Camada 1) | ≥ 80% linhas |
| Latência redirect p99 | < 100ms |
| Cold start Lambda | < 1s com SnapStart |
| Build CI | < 5 min |
