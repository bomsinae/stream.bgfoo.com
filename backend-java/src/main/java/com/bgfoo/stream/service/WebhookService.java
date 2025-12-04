package com.bgfoo.stream.service;

import com.bgfoo.stream.config.CloudflareProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;

@Slf4j
@Service
@RequiredArgsConstructor
public class WebhookService {

    private final CloudflareProperties cloudflareProperties;

    /**
     * Webhook 서명 검증
     */
    public boolean verifyWebhookSignature(String signatureHeader, String timestamp, String body) {
        if (signatureHeader == null || signatureHeader.isEmpty()) {
            log.warn("Missing webhook signature header");
            return false;
        }

        // 시그니처 헤더 파싱: "time=1234567890,sig1=abcd..."
        String sig1 = null;
        String[] parts = signatureHeader.split(",");
        for (String part : parts) {
            if (part.startsWith("sig1=")) {
                sig1 = part.substring(5);
                break;
            }
        }

        if (sig1 == null) {
            log.warn("No sig1 found in signature header");
            return false;
        }

        // 검증용 문자열 생성
        String stringToSign = timestamp + "." + body;

        try {
            // HMAC SHA-256 해시 생성
            Mac hmac = Mac.getInstance("HmacSHA256");
            SecretKeySpec secretKey = new SecretKeySpec(
                cloudflareProperties.getWebhookSecret().getBytes(StandardCharsets.UTF_8),
                "HmacSHA256"
            );
            hmac.init(secretKey);
            byte[] hash = hmac.doFinal(stringToSign.getBytes(StandardCharsets.UTF_8));

            // HEX 문자열로 변환
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) {
                    hexString.append('0');
                }
                hexString.append(hex);
            }

            String computedSignature = hexString.toString();
            
            // 서명 비교 (timing attack 방지를 위해 MessageDigest.isEqual 사용)
            boolean isValid = java.security.MessageDigest.isEqual(
                computedSignature.getBytes(StandardCharsets.UTF_8),
                sig1.getBytes(StandardCharsets.UTF_8)
            );

            if (!isValid) {
                log.warn("Webhook signature verification failed");
            }

            return isValid;

        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            log.error("Error verifying webhook signature", e);
            return false;
        }
    }
}
