package com.shortener.url.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class UrlResponse {
    private String id;
    private String shortCode;
    private String originalUrl;
    private String shortUrl;  // полная короткая ссылка (например, http://localhost:8080/abc123)
    private LocalDateTime createdAt;
    private LocalDateTime expiresAt;
    private Long clickCount;
}