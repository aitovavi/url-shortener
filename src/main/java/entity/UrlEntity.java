package com.shortener.url.entity;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Document(collection = "urls")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UrlEntity {

    @Id
    private String id;

    @Indexed(unique = true)
    private String shortCode;      // например: abc123

    private String originalUrl;    // длинная ссылка

    private LocalDateTime createdAt;

    private LocalDateTime expiresAt;  // опционально

    private Long clickCount = 0L;     // счётчик кликов

    private List<ClickInfo> clicks = new ArrayList<>();  // детальная статистика

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ClickInfo {
        private LocalDateTime clickTime;
        private String referer;      // откуда пришёл
        private String userAgent;    // браузер
        private String ipAddress;    // IP адрес
    }
}