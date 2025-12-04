package com.bgfoo.stream.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Data
@Configuration
@ConfigurationProperties(prefix = "cloudflare")
public class CloudflareProperties {
    private String accountId;
    private String apiToken;
    private String webhookSecret;
}
