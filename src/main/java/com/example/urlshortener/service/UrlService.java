package com.example.urlshortener.service;

import com.example.urlshortener.dto.ShortenRequest;
import com.example.urlshortener.dto.UrlResponse;
import com.example.urlshortener.model.Url;
import com.example.urlshortener.repository.UrlRepository;
import java.security.SecureRandom;
import java.time.Instant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UrlService {

    private static final String ALPHABET =
            "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    private static final int CODE_LENGTH = 6;

    private final SecureRandom random = new SecureRandom();
    private final UrlRepository repository;

    @Value("${app.base-url:http://localhost:8080}")
    private String baseUrl;

    public UrlService(UrlRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public UrlResponse create(ShortenRequest request) {
        String originalUrl = normalize(request.originalUrl());
        Url url = new Url();
        url.setShortCode(generateUniqueCode());
        url.setOriginalUrl(originalUrl);
        url.setCreatedAt(Instant.now());
        url.setVisitCount(0L);
        repository.save(url);
        return toResponse(url);
    }

    @Transactional
    public String resolve(String shortCode) {
        Url url = repository.findByShortCode(shortCode).orElseThrow();
        url.setVisitCount(url.getVisitCount() + 1);
        repository.save(url);
        return url.getOriginalUrl();
    }

    @Transactional(readOnly = true)
    public UrlResponse stats(String shortCode) {
        Url url = repository.findByShortCode(shortCode).orElseThrow();
        return toResponse(url);
    }

    private String generateUniqueCode() {
        String code;
        do {
            StringBuilder sb = new StringBuilder(CODE_LENGTH);
            for (int i = 0; i < CODE_LENGTH; i++) {
                sb.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
            }
            code = sb.toString();
        } while (repository.existsByShortCode(code));
        return code;
    }

    private String normalize(String url) {
        String trimmed = url.trim();
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            return trimmed;
        }
        return "https://" + trimmed;
    }

    private UrlResponse toResponse(Url url) {
        return new UrlResponse(
                url.getId(),
                url.getShortCode(),
                url.getOriginalUrl(),
                baseUrl + "/" + url.getShortCode(),
                url.getCreatedAt(),
                url.getVisitCount()
        );
    }
}
