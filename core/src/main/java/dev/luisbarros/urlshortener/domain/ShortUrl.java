package dev.luisbarros.urlshortener.domain;

import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbBean;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;

import java.time.Instant;

@DynamoDbBean
public class ShortUrl {

    private String code;
    private String originalUrl;
    private String createdAt;
    private long clickCount;
    private String userId;

    public ShortUrl() {
    }

    public ShortUrl(String code, String originalUrl) {
        this.code = code;
        this.originalUrl = originalUrl;
        this.createdAt = Instant.now().toString();
        this.clickCount = 0;
    }

    public ShortUrl(String code, String originalUrl, String userId) {
        this.code = code;
        this.originalUrl = originalUrl;
        this.userId = userId;
        this.createdAt = Instant.now().toString();
        this.clickCount = 0;
    }

    @DynamoDbPartitionKey
    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getOriginalUrl() {
        return originalUrl;
    }

    public void setOriginalUrl(String originalUrl) {
        this.originalUrl = originalUrl;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }

    public long getClickCount() {
        return clickCount;
    }

    public void setClickCount(long clickCount) {
        this.clickCount = clickCount;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    @Override
    public String toString() {
        return "ShortUrl{code='" + code + "', originalUrl='" + originalUrl + "', userId='" + userId + "', createdAt='" + createdAt + "', clickCount=" + clickCount + "}";
    }
}
