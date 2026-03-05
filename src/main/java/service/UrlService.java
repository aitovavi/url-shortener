package com.shortener.url.service;

import com.shortener.url.dto.UrlRequest;
import com.shortener.url.dto.UrlResponse;
import com.shortener.url.dto.StatsResponse;
import com.shortener.url.entity.UrlEntity;
import com.shortener.url.repository.UrlRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.net.HttpURLConnection;
import java.net.URL;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class UrlService {

    private final UrlRepository urlRepository;
    private final CacheService cacheService;

    private static final String CHARACTERS = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    private static final int CODE_LENGTH = 6;
    private static final Random RANDOM = new SecureRandom();

    // Создание короткой ссылки
    public UrlResponse createShortUrl(UrlRequest request) {
        log.info("Creating short URL for: {}", request.getOriginalUrl());

        // Проверяем, доступна ли ссылка
        if (!isUrlAccessible(request.getOriginalUrl())) {
            throw new RuntimeException("URL is not accessible or does not exist");
        }

        String shortCode = request.getCustomShortCode();

        if (shortCode != null && !shortCode.isEmpty()) {
            // Проверяем, не занят ли кастомный код
            if (urlRepository.existsByShortCode(shortCode)) {
                throw new RuntimeException("Short code '" + shortCode + "' is already taken");
            }
            // Проверяем длину
            if (shortCode.length() < 3 || shortCode.length() > 20) {
                throw new RuntimeException("Custom code must be between 3 and 20 characters");
            }
        } else {
            // Генерируем случайный код
            shortCode = generateShortCode();
        }

        UrlEntity urlEntity = new UrlEntity();
        urlEntity.setShortCode(shortCode);
        urlEntity.setOriginalUrl(request.getOriginalUrl());
        urlEntity.setCreatedAt(LocalDateTime.now());
        urlEntity.setClickCount(0L);

        // Устанавливаем срок действия, если указан
        if (request.getExpiresInDays() != null && request.getExpiresInDays() > 0) {
            urlEntity.setExpiresAt(LocalDateTime.now().plusDays(request.getExpiresInDays()));
        }

        UrlEntity saved = urlRepository.save(urlEntity);
        log.info("Short URL created with code: {}", shortCode);

        // Кэшируем для быстрого доступа
        cacheService.cacheUrl(shortCode, saved.getOriginalUrl());

        return mapToResponse(saved);
    }

    // Получение оригинального URL по короткому коду
    @Cacheable(value = "urls", key = "#shortCode", unless = "#result == null")
    public String getOriginalUrl(String shortCode) {
        log.info("Looking up URL for code: {}", shortCode);

        // Сначала проверяем в кэше
        String cachedUrl = cacheService.getCachedUrl(shortCode);
        if (cachedUrl != null) {
            log.info("Found in cache: {}", shortCode);
            return cachedUrl;
        }

        // Если нет в кэше - ищем в БД
        UrlEntity urlEntity = urlRepository.findByShortCode(shortCode)
                .orElseThrow(() -> new RuntimeException("URL not found for code: " + shortCode));

        // Проверяем, не истёк ли срок
        if (urlEntity.getExpiresAt() != null && urlEntity.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new RuntimeException("URL has expired");
        }

        // Кэшируем для будущих запросов
        cacheService.cacheUrl(shortCode, urlEntity.getOriginalUrl());

        return urlEntity.getOriginalUrl();
    }

    // Обработка клика по ссылке
    @CacheEvict(value = "stats", key = "#shortCode")
    public void recordClick(String shortCode, String referer, String userAgent, String ipAddress) {
        log.info("Recording click for code: {}", shortCode);

        UrlEntity urlEntity = urlRepository.findByShortCode(shortCode)
                .orElseThrow(() -> new RuntimeException("URL not found for code: " + shortCode));

        // Увеличиваем счётчик кликов
        urlEntity.setClickCount(urlEntity.getClickCount() + 1);

        // Добавляем детальную информацию о клике
        UrlEntity.ClickInfo clickInfo = new UrlEntity.ClickInfo(
                LocalDateTime.now(),
                referer,
                userAgent,
                ipAddress
        );

        if (urlEntity.getClicks() == null) {
            urlEntity.setClicks(new java.util.ArrayList<>());
        }
        urlEntity.getClicks().add(clickInfo);

        urlRepository.save(urlEntity);
        log.info("Click recorded for code: {}, total clicks: {}", shortCode, urlEntity.getClickCount());
    }

    // Получение статистики по ссылке
    @Cacheable(value = "stats", key = "#shortCode")
    public StatsResponse getUrlStats(String shortCode) {
        log.info("Getting stats for code: {}", shortCode);

        UrlEntity urlEntity = urlRepository.findByShortCode(shortCode)
                .orElseThrow(() -> new RuntimeException("URL not found for code: " + shortCode));

        StatsResponse response = mapToStatsResponse(urlEntity);

        // Расширенная статистика
        if (urlEntity.getClicks() != null) {
            // Статистика по дням
            Map<String, Long> clicksByDay = urlEntity.getClicks().stream()
                    .collect(Collectors.groupingBy(
                            click -> click.getClickTime().toLocalDate().toString(),
                            Collectors.counting()
                    ));
            response.setClicksByDay(clicksByDay);

            // Статистика по браузерам
            Map<String, Long> clicksByBrowser = urlEntity.getClicks().stream()
                    .collect(Collectors.groupingBy(
                            click -> parseUserAgent(click.getUserAgent()),
                            Collectors.counting()
                    ));
            response.setClicksByBrowser(clicksByBrowser);

            // Статистика по реферерам
            Map<String, Long> clicksByReferer = urlEntity.getClicks().stream()
                    .filter(click -> click.getReferer() != null)
                    .collect(Collectors.groupingBy(
                            click -> {
                                try {
                                    return new URL(click.getReferer()).getHost();
                                } catch (Exception e) {
                                    return "direct";
                                }
                            },
                            Collectors.counting()
                    ));
            response.setClicksByReferer(clicksByReferer);
        }

        return response;
    }

    // Удаление просроченных ссылок
    public void deleteExpiredUrls() {
        log.info("Deleting expired URLs");
        LocalDateTime now = LocalDateTime.now();
        List<UrlEntity> expired = urlRepository.findByExpiresAtBefore(now);

        for (UrlEntity url : expired) {
            cacheService.evictFromCache(url.getShortCode());
            urlRepository.delete(url);
            log.info("Deleted expired URL: {}", url.getShortCode());
        }
    }

    // Генерация уникального короткого кода
    private String generateShortCode() {
        String code;
        do {
            StringBuilder sb = new StringBuilder(CODE_LENGTH);
            for (int i = 0; i < CODE_LENGTH; i++) {
                sb.append(CHARACTERS.charAt(RANDOM.nextInt(CHARACTERS.length())));
            }
            code = sb.toString();
        } while (urlRepository.existsByShortCode(code));

        return code;
    }

    // Проверка доступности URL
    private boolean isUrlAccessible(String url) {
        try {
            HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
            connection.setRequestMethod("HEAD");
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(5000);
            int responseCode = connection.getResponseCode();
            return responseCode >= 200 && responseCode < 400;
        } catch (Exception e) {
            log.warn("URL not accessible: {}", url);
            return false;
        }
    }

    // Маппинг Entity -> Response
    private UrlResponse mapToResponse(UrlEntity entity) {
        UrlResponse response = new UrlResponse();
        response.setId(entity.getId());
        response.setShortCode(entity.getShortCode());
        response.setOriginalUrl(entity.getOriginalUrl());
        response.setShortUrl("http://localhost:3000/" + entity.getShortCode()); // исправил порт на 3000
        response.setCreatedAt(entity.getCreatedAt());
        response.setExpiresAt(entity.getExpiresAt());
        response.setClickCount(entity.getClickCount());
        return response;
    }

    // Маппинг Entity -> StatsResponse
    private StatsResponse mapToStatsResponse(UrlEntity entity) {
        StatsResponse response = new StatsResponse();
        response.setShortCode(entity.getShortCode());
        response.setOriginalUrl(entity.getOriginalUrl());
        response.setTotalClicks(entity.getClickCount());
        response.setCreatedAt(entity.getCreatedAt());
        response.setExpiresAt(entity.getExpiresAt());

        if (entity.getClicks() != null) {
            response.setRecentClicks(entity.getClicks().stream()
                    .limit(10)
                    .map(this::mapToClickInfoDto)
                    .collect(Collectors.toList()));
        }

        return response;
    }

    private StatsResponse.ClickInfoDto mapToClickInfoDto(UrlEntity.ClickInfo clickInfo) {
        StatsResponse.ClickInfoDto dto = new StatsResponse.ClickInfoDto();
        dto.setClickTime(clickInfo.getClickTime());
        dto.setReferer(clickInfo.getReferer());
        dto.setBrowser(parseUserAgent(clickInfo.getUserAgent()));
        dto.setIpAddress(clickInfo.getIpAddress());
        return dto;
    }

    private String parseUserAgent(String userAgent) {
        if (userAgent == null) return "Unknown";
        if (userAgent.contains("Chrome")) return "Chrome";
        if (userAgent.contains("Firefox")) return "Firefox";
        if (userAgent.contains("Safari")) return "Safari";
        if (userAgent.contains("Edge")) return "Edge";
        return "Other";
    }
}