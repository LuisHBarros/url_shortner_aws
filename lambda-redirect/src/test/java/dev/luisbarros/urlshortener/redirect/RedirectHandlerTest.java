package dev.luisbarros.urlshortener.redirect;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.LambdaLogger;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyRequestEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyResponseEvent;
import dev.luisbarros.urlshortener.domain.ShortUrl;
import dev.luisbarros.urlshortener.repository.ShortUrlRepository;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class RedirectHandlerTest {

    @Test
    void returns301AndLocation_whenCodeExists() {
        ShortUrlRepository repo = mock(ShortUrlRepository.class);
        when(repo.findByCode("abc")).thenReturn(Optional.of(new ShortUrl("abc", "https://example.com")));

        RedirectHandler handler = new RedirectHandler(repo);

        APIGatewayProxyRequestEvent event = new APIGatewayProxyRequestEvent();
        event.setPathParameters(Map.of("code", "abc"));

        APIGatewayProxyResponseEvent response = handler.handleRequest(event, null);

        assertThat(response.getStatusCode()).isEqualTo(301);
        assertThat(response.getHeaders()).containsEntry("Location", "https://example.com");
        assertThat(response.getHeaders()).containsEntry("Content-Type", "application/json");
        assertThat(response.getBody()).contains("originalUrl");
        assertThat(response.getBody()).contains("https://example.com");
        verify(repo).incrementClickCount("abc");
    }

    @Test
    void returns404Json_whenNotFound() {
        ShortUrlRepository repo = mock(ShortUrlRepository.class);
        when(repo.findByCode("missing")).thenReturn(Optional.empty());

        RedirectHandler handler = new RedirectHandler(repo);

        APIGatewayProxyRequestEvent event = new APIGatewayProxyRequestEvent();
        event.setPathParameters(Map.of("code", "missing"));

        APIGatewayProxyResponseEvent response = handler.handleRequest(event, null);

        assertThat(response.getStatusCode()).isEqualTo(404);
        assertThat(response.getHeaders()).containsEntry("Content-Type", "application/json");
        assertThat(response.getBody()).contains("Not found");
        verify(repo, never()).incrementClickCount(anyString());
    }

    @Test
    void returns400_whenCodeMissingOrBlank() {
        ShortUrlRepository repo = mock(ShortUrlRepository.class);
        RedirectHandler handler = new RedirectHandler(repo);

        APIGatewayProxyRequestEvent event = new APIGatewayProxyRequestEvent();
        event.setPath("/");

        APIGatewayProxyResponseEvent response = handler.handleRequest(event, null);

        assertThat(response.getStatusCode()).isEqualTo(400);
        verify(repo, never()).findByCode(anyString());
    }

    @Test
    void stillRedirects_whenIncrementFails() {
        ShortUrlRepository repo = mock(ShortUrlRepository.class);
        when(repo.findByCode("abc")).thenReturn(Optional.of(new ShortUrl("abc", "https://example.com")));
        doThrow(new RuntimeException("ddb down")).when(repo).incrementClickCount("abc");

        Context ctx = mock(Context.class);
        LambdaLogger logger = mock(LambdaLogger.class);
        when(ctx.getLogger()).thenReturn(logger);

        RedirectHandler handler = new RedirectHandler(repo);

        APIGatewayProxyRequestEvent event = new APIGatewayProxyRequestEvent();
        event.setPathParameters(Map.of("code", "abc"));

        APIGatewayProxyResponseEvent response = handler.handleRequest(event, ctx);

        assertThat(response.getStatusCode()).isEqualTo(301);
        assertThat(response.getHeaders()).containsEntry("Location", "https://example.com");
        verify(logger).log(contains("Failed to increment clickCount"));
    }
}
