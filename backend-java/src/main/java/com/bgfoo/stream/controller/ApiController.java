package com.bgfoo.stream.controller;

import com.bgfoo.stream.dto.TusUploadRequest;
import com.bgfoo.stream.service.CloudflareService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ApiController {

    private final CloudflareService cloudflareService;

    /**
     * TUS 업로드 URL 발급
     */
    @PostMapping("/get-tus-url")
    public ResponseEntity<?> getTusUrl(@RequestBody TusUploadRequest request) {
        if (request.getFileSize() == null || request.getFileSize() <= 0) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Missing or invalid fileSize in request"));
        }

        try {
            String uploadUrl = cloudflareService.createTusUploadUrl(request.getFileSize())
                    .block();

            if (uploadUrl == null || uploadUrl.isEmpty()) {
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                        .body(Map.of("error", "No Location header in response"));
            }

            HttpHeaders headers = new HttpHeaders();
            headers.set(HttpHeaders.LOCATION, uploadUrl);
            headers.set(HttpHeaders.ACCESS_CONTROL_EXPOSE_HEADERS, HttpHeaders.LOCATION);

            return ResponseEntity.ok()
                    .headers(headers)
                    .build();

        } catch (Exception e) {
            log.error("Error creating TUS upload URL", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * 비디오 목록 조회
     */
    @GetMapping("/videos")
    public ResponseEntity<String> getVideos() {
        try {
            String videos = cloudflareService.getVideos().block();
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_TYPE, "application/json")
                    .body(videos);

        } catch (Exception e) {
            log.error("Error getting videos", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("{\"error\": \"" + e.getMessage() + "\"}");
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
