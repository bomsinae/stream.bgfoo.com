package com.bgfoo.stream.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;

import java.util.Arrays;

@Configuration
public class CorsConfig {

    @Bean
    public CorsFilter corsFilter() {
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        
        // API 엔드포인트 CORS 설정 (개발 환경 + 프로덕션)
        CorsConfiguration apiConfig = new CorsConfiguration();
        apiConfig.setAllowCredentials(false);  // credentials 비활성화
        apiConfig.addAllowedOriginPattern("*");  // 모든 origin 허용
        apiConfig.setAllowedHeaders(Arrays.asList("*"));
        apiConfig.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        apiConfig.setExposedHeaders(Arrays.asList("Location"));
        apiConfig.setMaxAge(3600L);
        source.registerCorsConfiguration("/api/**", apiConfig);
        
        // Webhook 엔드포인트 CORS 설정
        CorsConfiguration webhookConfig = new CorsConfiguration();
        webhookConfig.addAllowedOriginPattern("*");
        webhookConfig.setAllowedHeaders(Arrays.asList("*"));
        webhookConfig.setAllowedMethods(Arrays.asList("POST", "OPTIONS"));
        source.registerCorsConfiguration("/webhook/**", webhookConfig);
        
        return new CorsFilter(source);
    }
}
