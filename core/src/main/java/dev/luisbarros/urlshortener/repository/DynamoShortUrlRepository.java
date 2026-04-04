package dev.luisbarros.urlshortener.repository;

import dev.luisbarros.urlshortener.domain.ShortUrl;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.Key;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;
import software.amazon.awssdk.enhanced.dynamodb.model.QueryEnhancedRequest;
import software.amazon.awssdk.enhanced.dynamodb.model.QueryConditional;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.DynamoDbClientBuilder;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;

import java.net.URI;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class DynamoShortUrlRepository implements ShortUrlRepository {

    private static final String TABLE_NAME_ENV = "DYNAMO_TABLE_NAME";
    private static final String REGION_ENV = "AWS_REGION";
    private static final String ENDPOINT_ENV = "AWS_ENDPOINT_URL";

    private final String tableName;
    private final DynamoDbEnhancedClient enhancedClient;
    private final DynamoDbClient dynamoDbClient;
    private final DynamoDbTable<ShortUrl> shortUrlTable;

    public DynamoShortUrlRepository() {
        this.tableName = requireEnv(TABLE_NAME_ENV);

        DynamoDbClientBuilder ddbBuilder = DynamoDbClient.builder()
                .region(Region.of(requireEnv(REGION_ENV)))  
                .credentialsProvider(DefaultCredentialsProvider.create());

        String endpointOverride = System.getenv(ENDPOINT_ENV);
        if (endpointOverride != null && !endpointOverride.isBlank()) {
            ddbBuilder = ddbBuilder.endpointOverride(URI.create(endpointOverride));
        }

        this.dynamoDbClient = ddbBuilder.build();
        this.enhancedClient = DynamoDbEnhancedClient.builder()
                .dynamoDbClient(dynamoDbClient)
                .build();

        this.shortUrlTable = enhancedClient.table(tableName, TableSchema.fromBean(ShortUrl.class));
    }

    public DynamoShortUrlRepository(DynamoDbClient dynamoDbClient, DynamoDbEnhancedClient enhancedClient, String tableName) {
        if (dynamoDbClient == null) {
            throw new IllegalArgumentException("dynamoDbClient is required");
        }
        if (enhancedClient == null) {
            throw new IllegalArgumentException("enhancedClient is required");
        }
        if (tableName == null || tableName.isBlank()) {
            throw new IllegalArgumentException("tableName is required");
        }

        this.dynamoDbClient = dynamoDbClient;
        this.enhancedClient = enhancedClient;
        this.tableName = tableName;
        this.shortUrlTable = enhancedClient.table(tableName, TableSchema.fromBean(ShortUrl.class));
    }

    @Override
    public void save(ShortUrl shortUrl) {
        shortUrlTable.putItem(shortUrl);
    }

    @Override
    public Optional<ShortUrl> findByCode(String code) {
        if (code == null || code.isBlank()) {
            return Optional.empty();
        }

        ShortUrl item = shortUrlTable.getItem(Key.builder().partitionValue(code).build());
        return Optional.ofNullable(item);
    }

    @Override
    public void incrementClickCount(String code) {
        if (code == null || code.isBlank()) {
            return;
        }

        Map<String, AttributeValue> key = Map.of(
                "code", AttributeValue.builder().s(code).build()
        );

        Map<String, String> expressionAttributeNames = Map.of(
                "#cc", "clickCount"
        );

        Map<String, AttributeValue> expressionAttributeValues = new HashMap<>();
        expressionAttributeValues.put(":inc", AttributeValue.builder().n("1").build());
        expressionAttributeValues.put(":zero", AttributeValue.builder().n("0").build());

        UpdateItemRequest request = UpdateItemRequest.builder()
                .tableName(tableName)
                .key(key)
                .updateExpression("SET #cc = if_not_exists(#cc, :zero) + :inc")
                .expressionAttributeNames(expressionAttributeNames)
                .expressionAttributeValues(expressionAttributeValues)
                .returnValues(ReturnValue.NONE)
                .build();

        dynamoDbClient.updateItem(request);
    }

    @Override
    public List<ShortUrl> findByUserId(String userId) {
        if (userId == null || userId.isBlank()) {
            return List.of();
        }

        DynamoDbTable<ShortUrl> indexTable = enhancedClient.table(
                tableName + ".user-urls-index",
                TableSchema.fromBean(ShortUrl.class)
        );

        QueryEnhancedRequest query = QueryEnhancedRequest.builder()
                .queryConditional(QueryConditional.keyEqualTo(Key.builder().partitionValue(userId).build()))
                .build();

        return indexTable.query(query).items().stream().toList();
    }

    private static String requireEnv(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Missing required environment variable: " + name);
        }
        return value;
    }
}
