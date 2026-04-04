package dev.luisbarros.urlshortener.redirect;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyRequestEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyResponseEvent;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.luisbarros.urlshortener.domain.ShortUrl;
import dev.luisbarros.urlshortener.redirect.dto.ErrorResponse;
import dev.luisbarros.urlshortener.redirect.dto.RedirectResponse;
import dev.luisbarros.urlshortener.repository.DynamoShortUrlRepository;
import dev.luisbarros.urlshortener.repository.ShortUrlRepository;

import java.util.Map;
import java.util.Optional;

public class RedirectHandler implements RequestHandler<APIGatewayProxyRequestEvent, APIGatewayProxyResponseEvent> {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private final ShortUrlRepository shortUrlRepository;

    public RedirectHandler() {
        this(new DynamoShortUrlRepository());
    }

    public RedirectHandler(ShortUrlRepository shortUrlRepository) {
        if (shortUrlRepository == null) {
            throw new IllegalArgumentException("shortUrlRepository is required");
        }
        this.shortUrlRepository = shortUrlRepository;
    }

    @Override
    public APIGatewayProxyResponseEvent handleRequest(APIGatewayProxyRequestEvent event, Context context) {
        String code = extractCode(event);
        if (code == null || code.isBlank()) {
            return jsonResponse(400, new ErrorResponse("Missing code"));
        }

        Optional<ShortUrl> shortUrlOpt = shortUrlRepository.findByCode(code);
        if (shortUrlOpt.isEmpty()) {
            return jsonResponse(404, new ErrorResponse("Not found"));
        }

        try {
            shortUrlRepository.incrementClickCount(code);
        } catch (RuntimeException e) {
            if (context != null && context.getLogger() != null) {
                context.getLogger().log("Failed to increment clickCount for code=" + code + ": " + e.getMessage());
            }
        }

        String location = shortUrlOpt.get().getOriginalUrl();
        return new APIGatewayProxyResponseEvent()
                .withStatusCode(301)
                .withHeaders(Map.of(
                        "Location", location,
                        "Content-Type", "application/json"
                ))
                .withBody(toJson(new RedirectResponse(location)));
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

    private static String extractCode(APIGatewayProxyRequestEvent event) {
        if (event == null) {
            return null;
        }

        Map<String, String> pathParameters = event.getPathParameters();
        if (pathParameters != null) {
            String code = pathParameters.get("code");
            if (code != null && !code.isBlank()) {
                return code;
            }
        }

        String path = event.getPath();
        if (path == null || path.isBlank()) {
            return null;
        }

        String trimmed = path;
        while (trimmed.startsWith("/")) {
            trimmed = trimmed.substring(1);
        }
        if (trimmed.isBlank()) {
            return null;
        }

        int slashIdx = trimmed.indexOf('/');
        if (slashIdx >= 0) {
            return trimmed.substring(0, slashIdx);
        }
        return trimmed;
    }
}
