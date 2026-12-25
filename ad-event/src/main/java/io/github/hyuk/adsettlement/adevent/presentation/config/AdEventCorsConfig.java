package io.github.hyuk.adsettlement.adevent.presentation.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class AdEventCorsConfig implements WebMvcConfigurer {
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/v1/ad-events/impressions")
                .allowedOrigins("*")
                .allowedMethods("POST")
                .allowedHeaders("Content-Type", "Idempotency-Key");

        registry.addMapping("/api/v1/ad-events/clicks")
                .allowedOrigins("*")
                .allowedMethods("POST")
                .allowedHeaders("Content-Type", "Idempotency-Key");

        registry.addMapping("/api/v1/ad-events/hides")
                .allowedOrigins("*")
                .allowedMethods("POST")
                .allowedHeaders("Content-Type");
    }
}
