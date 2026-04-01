# Testing Strategy

## Camadas de Teste

### Camada 1 — Unitários Puros (implementada)
**Escopo:** Lógica de negócio sem qualquer infraestrutura
**Ferramentas:** JUnit 5, Mockito
**Execução:** `mvn test` — milissegundos, sem rede, sem banco

| Classe Testada | Teste | O que valida |
|----------------|-------|-------------|
| `Base62Encoder` | `Base62EncoderTest` | Comprimento 7, alfabeto válido, unicidade |
| `ShortenHandler` | `ShortenHandlerTest` | 201 com URL válida, 400 com URL nula, 400 com URL inválida |
| `RedirectHandler` | `RedirectHandlerTest` | 301 com código válido, 404 com código inexistente |

**Padrão Mockito:**
```java
@ExtendWith(MockitoExtension.class)
class ShortenHandlerTest {
    @Mock ShortUrlRepository repository;
    @InjectMocks ShortenHandler handler;

    @Test
    void handleRequest_validUrl_returns201() { ... }

    @Test
    void handleRequest_nullUrl_returns400() { ... }
}
```

### Camada 2 — Integração com DynamoDB Local (planejada — M2)
**Ferramentas:** Testcontainers + DynamoDB Local Docker image
**Escopo:** `DynamoShortUrlRepository` contra banco real local

### Camada 3 — E2E (planejada — M2)
**Ferramentas:** REST Assured ou AWS SDK direto contra ambiente staging
**Escopo:** Fluxo completo shorten → redirect

## Coverage Target

| Camada | Alvo |
|--------|------|
| Camada 1 | ≥ 80% linhas |
| Camada 2 | Caminhos críticos (happy + not-found) |
| Camada 3 | Smoke tests apenas |

## Comando de Execução

```bash
# Todos os testes
mvn test

# Apenas módulo específico
mvn test -pl lambda-shorten

# Com relatório de cobertura (JaCoCo)
mvn verify -P coverage
```
