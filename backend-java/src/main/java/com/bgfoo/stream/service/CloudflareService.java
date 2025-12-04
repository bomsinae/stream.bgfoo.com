package com.bgfoo.stream.service;

import com.bgfoo.stream.config.CloudflareProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;

@Slf4j
@Service
@RequiredArgsConstructor
public class CloudflareService {

    private final CloudflareProperties cloudflareProperties;
    private final WebClient webClient = WebClient.builder().build();
    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * TUS 업로드 URL 생성 (direct_user=true)
     */
    public Mono<String> createTusUploadUrl(Long fileSize) {
        String url = String.format(
            "https://api.cloudflare.com/client/v4/accounts/%s/stream?direct_user=true",
            cloudflareProperties.getAccountId()
        );

        return webClient.post()
                .uri(url)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + cloudflareProperties.getApiToken())
                .header("Tus-Resumable", "1.0.0")
                .header("Upload-Length", String.valueOf(fileSize))
                .retrieve()
                .toBodilessEntity()
                .map(response -> {
                    String location = response.getHeaders().getFirst(HttpHeaders.LOCATION);
                    log.info("TUS upload URL created: {}", location);
                    return location;
                })
                .onErrorResume(WebClientResponseException.class, ex -> {
                    log.error("Failed to create TUS upload URL: {}", ex.getMessage());
                    return Mono.error(new RuntimeException("Failed to create TUS upload URL", ex));
                });
    }

    /**
     * 비디오 목록 조회 (result 배열만 반환 - Python 백엔드와 동일)
     */
    public Mono<String> getVideos() {
        String url = String.format(
            "https://api.cloudflare.com/client/v4/accounts/%s/stream",
            cloudflareProperties.getAccountId()
        );

        return webClient.get()
                .uri(url)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + cloudflareProperties.getApiToken())
                .accept(MediaType.APPLICATION_JSON)
                .retrieve()
                .bodyToMono(String.class)
                .map(response -> {
                    try {
                        // Cloudflare 응답에서 "result" 배열만 추출 (Python 백엔드와 동일)
                        JsonNode root = objectMapper.readTree(response);
                        JsonNode result = root.get("result");
                        
                        if (result == null) {
                            log.warn("No 'result' field in Cloudflare response");
                            return "[]";
                        }
                        
                        log.debug("Videos retrieved successfully");
                        return objectMapper.writeValueAsString(result);
                    } catch (Exception e) {
                        log.error("Failed to parse Cloudflare response", e);
                        return "[]";
                    }
                })
                .onErrorResume(WebClientResponseException.class, ex -> {
                    log.error("Failed to get videos: {}", ex.getMessage());
                    return Mono.error(new RuntimeException("Failed to get videos", ex));
                });
    }
}
