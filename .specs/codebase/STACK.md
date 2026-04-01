# Stack

## Runtime
- **Java 21** (Amazon Corretto 21) — target para AWS Lambda
- **Maven 3.9+** — build e gerenciamento de dependências

## AWS Services
| Serviço | Uso |
|---------|-----|
| AWS Lambda | Execução das funções (shorten, redirect, stats) |
| Amazon DynamoDB | Persistência de URLs curtas |
| Amazon CloudFront | CDN + edge caching para redirects |
| Amazon S3 | Logs de cliques (fase 3) |
| API Gateway | HTTP API → Lambda proxy integration |

## Bibliotecas Principais
| Lib | Versão | Uso |
|-----|--------|-----|
| `aws-lambda-java-core` | 1.2.3 | `RequestHandler`, `Context` |
| `aws-lambda-java-events` | 3.13.0 | `APIGatewayProxyRequestEvent/ResponseEvent` |
| `software.amazon.awssdk:dynamodb-enhanced` | 2.25.x | `DynamoDbEnhancedClient`, `@DynamoDbBean` |
| `com.fasterxml.jackson.core:jackson-databind` | 2.17.x | Serialização JSON |
| `org.junit.jupiter:junit-jupiter` | 5.10.x | Testes unitários |
| `org.mockito:mockito-core` | 5.x | Mocking do repositório |

## Build & Deploy
- **Maven Shade Plugin** — uber-jar por módulo Lambda
- **Terraform** — provisionamento de infra AWS
- **GitHub Actions** — CI/CD (build + terraform apply)

## Versões Centralizadas
Gerenciadas no `pom.xml` do parent via `<properties>` e `<dependencyManagement>`.
