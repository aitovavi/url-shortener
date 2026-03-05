package com.shortener.url.dto;

import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Data
public class StatsResponse {
    private String shortCode;
    private String originalUrl;
    private Long totalClicks;
    private LocalDateTime createdAt;
    private LocalDateTime expiresAt;
    private List<ClickInfoDto> recentClicks;

    // ✅ Новые поля для расширенной статистики
    private Map<String, Long> clicksByDay;
    private Map<String, Long> clicksByBrowser;
    private Map<String, Long> clicksByReferer;

    @Data
    public static class ClickInfoDto {
        private LocalDateTime clickTime;
        private String referer;
        private String browser;
        private String ipAddress;
    }
}