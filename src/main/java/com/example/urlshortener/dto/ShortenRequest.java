package com.example.urlshortener.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ShortenRequest(
        @NotBlank(message = "originalUrl must not be blank")
        @Size(max = 2048, message = "originalUrl must be at most 2048 characters")
        String originalUrl
) {
}
