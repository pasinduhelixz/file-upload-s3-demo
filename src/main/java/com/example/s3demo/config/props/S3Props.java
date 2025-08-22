package com.example.s3demo.config.props;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter @Setter
@ConfigurationProperties(prefix = "app.s3")
public class S3Props {
    @NotBlank private String bucket;
    @NotBlank private String region;
    private String publicBaseUrl; // optional helper for public buckets
}