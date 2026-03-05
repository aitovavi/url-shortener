package com.shortener.url.controller;

import com.shortener.url.service.UrlService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.view.RedirectView;

@RestController
@RequiredArgsConstructor
@Slf4j
public class RedirectController {

    private final UrlService urlService;

    @GetMapping("/{shortCode}")
    public RedirectView redirectToOriginalUrl(
            @PathVariable String shortCode,
            HttpServletRequest request) {

        log.info("Redirect request for code: {}", shortCode);

        try {
            // Получаем оригинальный URL
            String originalUrl = urlService.getOriginalUrl(shortCode);

            // Записываем информацию о клике
            String referer = request.getHeader("Referer");
            String userAgent = request.getHeader("User-Agent");
            String ipAddress = request.getRemoteAddr();

            urlService.recordClick(shortCode, referer, userAgent, ipAddress);

            // Делаем редирект
            RedirectView redirectView = new RedirectView();
            redirectView.setUrl(originalUrl);
            redirectView.setStatusCode(HttpStatus.FOUND); // 302 Found
            return redirectView;

        } catch (RuntimeException e) {
            log.error("Error during redirect for code {}: {}", shortCode, e.getMessage());
            RedirectView redirectView = new RedirectView();
            redirectView.setUrl("/error?message=" + e.getMessage());
            return redirectView;
        }
    }
}