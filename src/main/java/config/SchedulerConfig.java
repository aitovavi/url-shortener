package com.shortener.url.config;

import com.shortener.url.service.UrlService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

@Configuration
@EnableScheduling
@RequiredArgsConstructor
@Slf4j
public class SchedulerConfig {

    private final UrlService urlService;

    // Запускаем каждый день в 3 часа ночи
    @Scheduled(cron = "0 0 3 * * ?")
    public void cleanupExpiredUrls() {
        log.info("Running scheduled cleanup of expired URLs");
        urlService.deleteExpiredUrls();
    }
}