package com.example.urlshortener.dto;

import java.time.Instant;

public record UrlResponse(
        Long id,
        String shortCode,
        String originalUrl,
        String shortUrl,
        Instant createdAt,
        long visitCount
) {
}
