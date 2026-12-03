package com.miguelsouza.faturamento.bucket;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.bucket")
public record BucketProperties(
        long maxFileSize
) {
}