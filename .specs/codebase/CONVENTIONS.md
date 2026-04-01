# Conventions

## Package Structure
```
dev.luisbarros.urlshortener
├── domain/          # Entidades (ShortUrl)
├── repository/      # Interface + impl DynamoDB
├── util/            # Utilitários puros (Base62Encoder)
├── shorten/         # Handler + DTOs do lambda-shorten
├── redirect/        # Handler + DTOs do lambda-redirect
└── stats/           # Handler do lambda-stats (fase 3)
```

## Naming Conventions

| Artefato | Padrão | Exemplo |
|----------|--------|---------|
| Entidade de domínio | `PascalCase` substantivo | `ShortUrl` |
| Repositório interface | `<Entidade>Repository` | `ShortUrlRepository` |
| Repositório impl | `Dynamo<Entidade>Repository` | `DynamoShortUrlRepository` |
| Lambda handler | `<Funcao>Handler` | `ShortenHandler`, `RedirectHandler` |
| DTO entrada | `<Funcao>Request` | `ShortenRequest` |
| DTO saída | `<Funcao>Response` | `ShortenResponse` |
| Encoder/Util | `<Algo>Encoder` / `<Algo>Util` | `Base62Encoder` |
| Teste unitário | `<Classe>Test` | `Base62EncoderTest` |

## Code Style

- **Indentação:** 4 espaços (Java padrão)
- **Linhas:** máximo 120 chars
- **Imports:** sem wildcard (`import java.util.*` — proibido)
- **Logs:** usar `context.getLogger()` dentro de handlers; nada de `System.out.println`
- **Construtores:** construtor explícito com todos os campos + construtor default (requerido pelo enhanced client)

## Error Handling

- Handler retorna `4xx` via `APIGatewayProxyResponseEvent` com body JSON `{"error": "mensagem"}`
- Handler retorna `5xx` apenas para erros inesperados (nunca expor stack trace ao cliente)
- Lançar `IllegalArgumentException` para validações de entrada → handler captura e retorna 400

## Testing Conventions

- **Camada 1:** JUnit 5 + Mockito — sem infra, sem rede
- Nomes de teste: `methodName_scenario_expectedBehavior()` (ex: `encode_sevenChars_returnsString`)
- Usar `@ExtendWith(MockitoExtension.class)` e `@Mock` / `@InjectMocks`
- Asserções com `assertThat` do AssertJ ou `assertEquals` do JUnit (sem misturar)
- Um `@Test` por comportamento, não por método
