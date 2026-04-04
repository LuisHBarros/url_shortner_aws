package dev.luisbarros.urlshornert.shorten;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyRequestEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyRequestEvent.ProxyRequestContext;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyResponseEvent;

import dev.luisbarros.urlshortener.domain.ShortUrl;
import dev.luisbarros.urlshortener.repository.ShortUrlRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class ShortenHandlerTest {

    @Mock
    private ShortUrlRepository shortUrlRepository;

    @Mock
    private Context context;

    @Captor
    private ArgumentCaptor<ShortUrl> shortUrlCaptor;

    @Test
    void handleRequest_whenEventIsNull_returns400() {
        ShortenHandler handler = new ShortenHandler(shortUrlRepository);

        APIGatewayProxyResponseEvent response = handler.handleRequest(null, context);

        assertThat(response.getStatusCode()).isEqualTo(400);
        assertThat(response.getHeaders()).containsEntry("Content-Type", "application/json");
        assertThat(response.getBody()).isEqualTo("{\"message\":\"Missing request\"}");
        verifyNoInteractions(shortUrlRepository);
    }

    @Test
    void handleRequest_whenBodyIsMissing_returns400() {
        ShortenHandler handler = new ShortenHandler(shortUrlRepository);

        APIGatewayProxyRequestEvent event = new APIGatewayProxyRequestEvent();
        event.setBody(null);

        APIGatewayProxyResponseEvent response = handler.handleRequest(event, context);

        assertThat(response.getStatusCode()).isEqualTo(400);
        assertThat(response.getBody()).isEqualTo("{\"message\":\"Missing body\"}");
        verifyNoInteractions(shortUrlRepository);
    }

    @Test
    void handleRequest_whenBodyIsBlank_returns400() {
        ShortenHandler handler = new ShortenHandler(shortUrlRepository);

        APIGatewayProxyRequestEvent event = new APIGatewayProxyRequestEvent();
        event.setBody("   ");

        APIGatewayProxyResponseEvent response = handler.handleRequest(event, context);

        assertThat(response.getStatusCode()).isEqualTo(400);
        assertThat(response.getBody()).isEqualTo("{\"message\":\"Missing body\"}");
        verifyNoInteractions(shortUrlRepository);
    }

    @Test
    void handleRequest_whenJsonIsInvalid_returns400() {
        ShortenHandler handler = new ShortenHandler(shortUrlRepository);

        APIGatewayProxyRequestEvent event = new APIGatewayProxyRequestEvent();
        event.setBody("not-json");

        APIGatewayProxyResponseEvent response = handler.handleRequest(event, context);

        assertThat(response.getStatusCode()).isEqualTo(400);
        assertThat(response.getBody()).isEqualTo("{\"message\":\"Invalid JSON body\"}");
        verifyNoInteractions(shortUrlRepository);
    }

    @Test
    void handleRequest_whenUrlIsMissing_returns400() {
        ShortenHandler handler = new ShortenHandler(shortUrlRepository);

        APIGatewayProxyRequestEvent event = new APIGatewayProxyRequestEvent();
        event.setBody("{\"url\":\"\"}");

        APIGatewayProxyResponseEvent response = handler.handleRequest(event, context);

        assertThat(response.getStatusCode()).isEqualTo(400);
        assertThat(response.getBody()).isEqualTo("{\"message\":\"Missing url\"}");
        verifyNoInteractions(shortUrlRepository);
    }

    @Test
    void handleRequest_whenRequestIsValid_withoutAuthorizer_savesAndReturns201() {
        ShortenHandler handler = new ShortenHandler(shortUrlRepository);

        String url = "https://example.com/a";
        APIGatewayProxyRequestEvent event = new APIGatewayProxyRequestEvent();
        event.setBody("{\"url\":\"" + url + "\"}");

        APIGatewayProxyResponseEvent response = handler.handleRequest(event, context);

        String expectedCode = generateExpectedCode(url, null);

        assertThat(response.getStatusCode()).isEqualTo(201);
        assertThat(response.getHeaders()).containsEntry("Content-Type", "application/json");
        assertThat(response.getBody()).isEqualTo("{\"code\":\"" + expectedCode + "\"}");

        verify(shortUrlRepository).save(shortUrlCaptor.capture());
        ShortUrl saved = shortUrlCaptor.getValue();
        assertThat(saved.getCode()).isEqualTo(expectedCode);
        assertThat(saved.getOriginalUrl()).isEqualTo(url);
        assertThat(saved.getUserId()).isNull();
    }

    @Test
    void handleRequest_whenRequestIsValid_withAuthorizerUserId_savesAndReturns201() {
        ShortenHandler handler = new ShortenHandler(shortUrlRepository);

        String url = "https://example.com/a";
        String userId = "user-123";

        APIGatewayProxyRequestEvent event = new APIGatewayProxyRequestEvent();
        event.setBody("{\"url\":\"" + url + "\"}");

        ProxyRequestContext requestContext = new ProxyRequestContext();
        requestContext.setAuthorizer(Map.of("userId", userId));
        event.setRequestContext(requestContext);

        APIGatewayProxyResponseEvent response = handler.handleRequest(event, context);

        String expectedCode = generateExpectedCode(url, userId);

        assertThat(response.getStatusCode()).isEqualTo(201);
        assertThat(response.getBody()).isEqualTo("{\"code\":\"" + expectedCode + "\"}");

        verify(shortUrlRepository).save(shortUrlCaptor.capture());
        ShortUrl saved = shortUrlCaptor.getValue();
        assertThat(saved.getCode()).isEqualTo(expectedCode);
        assertThat(saved.getOriginalUrl()).isEqualTo(url);
        assertThat(saved.getUserId()).isEqualTo(userId);
    }

    private static String generateExpectedCode(String url, String userId) {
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
}
