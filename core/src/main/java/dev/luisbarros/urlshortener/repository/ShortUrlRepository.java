package dev.luisbarros.urlshortener.repository;

import dev.luisbarros.urlshortener.domain.ShortUrl;

import java.util.Optional;

public interface ShortUrlRepository {

    void save(ShortUrl shortUrl);

    Optional<ShortUrl> findByCode(String code);

    void incrementClickCount(String code);
}
