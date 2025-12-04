package com.bgfoo.stream.controller;

import com.bgfoo.stream.service.WebhookService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/webhook")
@RequiredArgsConstructor
public class WebhookController {

    private final WebhookService webhookService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * Cloudflare Stream Webhook 수신
     */
    @PostMapping("/stream")
    public ResponseEntity<?> handleStreamWebhook(
            @RequestHeader(value = "Webhook-Signature", required = false) String signatureHeader,
            @RequestBody String body) {

        if (signatureHeader == null || signatureHeader.isEmpty()) {
            log.warn("Missing Webhook-Signature header");
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "Missing Signature Header"));
        }

        // 헤더에서 타임스탬프 추출
        String timestamp = null;
        String[] parts = signatureHeader.split(",");
        for (String part : parts) {
            if (part.startsWith("time=")) {
                timestamp = part.substring(5);
                break;
            }
        }

        if (timestamp == null) {
            log.warn("No timestamp found in signature header");
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "Invalid Signature Header"));
        }

        // 서명 검증
        if (!webhookService.verifyWebhookSignature(signatureHeader, timestamp, body)) {
            log.error("Webhook signature verification failed");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Invalid Signature"));
        }

        // Webhook 이벤트 처리
        try {
            JsonNode event = objectMapper.readTree(body);
            String uid = event.path("uid").asText();
            String status = event.path("status").path("state").asText();

            log.info("Webhook received: Video [{}] is [{}]", uid, status);

            // 상태별 처리
            if ("ready".equals(status)) {
                log.info("Video {} is ready for playback", uid);
                // TODO: DB 업데이트 로직 (필요시)
            } else if ("error".equals(status)) {
                String errorReason = event.path("status").path("errorReasonText").asText();
                log.error("Video {} encoding failed: {}", uid, errorReason);
                // TODO: 에러 처리 로직 (필요시)
            }

            return ResponseEntity.ok("OK");

        } catch (Exception e) {
            log.error("Error processing webhook", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * OPTIONS preflight 요청 처리
     */
    @RequestMapping(method = RequestMethod.OPTIONS, value = "/**")
    public ResponseEntity<?> handleOptions() {
        return ResponseEntity.ok().build();
    }
}
