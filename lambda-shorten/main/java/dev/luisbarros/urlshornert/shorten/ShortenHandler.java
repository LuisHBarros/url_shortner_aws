package dev.luisbarros.urlshornert.shorten;


import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyRequestEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyResponseEvent;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import dev.luisbarros.urlshornert.shorten.dto.ShortenResponse;
import dev.luisbarros.urlshornert.shorten.dto.ShorthenRequest;
import dev.luisbarros.urlshortener.domain.ShortUrl;
import dev.luisbarros.urlshortener.repository.DynamoShortUrlRepository;
import dev.luisbarros.urlshortener.repository.ShortUrlRepository;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Map;

public class ShortenHandler implements RequestHandler<APIGatewayProxyRequestEvent, APIGatewayProxyResponseEvent> {
    
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private final ShortUrlRepository shortUrlRepository;

    public ShortenHandler() {
        this(new DynamoShortUrlRepository());
    }

    public ShortenHandler(ShortUrlRepository shortUrlRepository) {
        if (shortUrlRepository == null) {
            throw new IllegalArgumentException("shortUrlRepository is required");
        }
        this.shortUrlRepository = shortUrlRepository;
    }

    @Override
    public APIGatewayProxyResponseEvent handleRequest(APIGatewayProxyRequestEvent event, Context context) {
        if (event == null) {
            return jsonResponse(400, Map.of("message", "Missing request"));
        }

        ShorthenRequest request;
        try {
            request = parseRequest(event.getBody());
        } catch (RuntimeException e) {
            return jsonResponse(400, Map.of("message", e.getMessage()));
        }

        if (request.url() == null || request.url().isBlank()) {
            return jsonResponse(400, Map.of("message", "Missing url"));
        }

        String userId = extractUserIdFromAuthorizer(event);
        String code = generateCode(request.url(), userId);
        ShortUrl shortUrl = new ShortUrl(code, request.url(), userId);
        shortUrlRepository.save(shortUrl);

        return jsonResponse(201, new ShortenResponse(code));
    }

    private static ShorthenRequest parseRequest(String body) {
        if (body == null || body.isBlank()) {
            throw new IllegalArgumentException("Missing body");
        }

        try {
            return OBJECT_MAPPER.readValue(body, ShorthenRequest.class);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Invalid JSON body");
        }
    }

    private static APIGatewayProxyResponseEvent jsonResponse(int statusCode, Object body) {
        return new APIGatewayProxyResponseEvent()
                .withStatusCode(statusCode)
                .withHeaders(Map.of("Content-Type", "application/json"))
                .withBody(toJson(body));
    }

    private static String toJson(Object body) {
        try {
            return OBJECT_MAPPER.writeValueAsString(body);
        } catch (JsonProcessingException e) {
            return "{\"message\":\"Serialization error\"}";
        }
    }

    private static String generateCode(String url, String userId) {
        String input = (userId == null ? "" : userId) + "|" + url;
        byte[] bytes;
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            bytes = digest.digest(input.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            bytes = input.getBytes(StandardCharsets.UTF_8);
        }

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < Math.min(bytes.length, 6); i++) {
            sb.append(String.format("%02x", bytes[i]));
        }
        return sb.toString();
    }

    private String extractUserIdFromAuthorizer(APIGatewayProxyRequestEvent event) {
        if (event.getRequestContext() == null || event.getRequestContext().getAuthorizer() == null) {
            return null;
        }
        return (String) event.getRequestContext().getAuthorizer().get("userId");
    }
    
}
