package com.example.s3demo.config;
import com.example.s3demo.config.props.S3Props;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.http.async.SdkAsyncHttpClient;
import software.amazon.awssdk.http.nio.netty.NettyNioAsyncHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3AsyncClient;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.transfer.s3.S3TransferManager;

@Configuration
@EnableConfigurationProperties(S3Props.class)
public class AwsS3Config {

    @Bean
    S3Client s3Client(S3Props props) {
        return S3Client.builder()
                .region(Region.of(props.getRegion()))
                .credentialsProvider(DefaultCredentialsProvider.create())
                .build();
    }

    @Bean
    SdkAsyncHttpClient s3AsyncHttpClient() {
        return NettyNioAsyncHttpClient.builder().build();
    }

    @Bean
    S3AsyncClient s3AsyncClient(S3Props props, SdkAsyncHttpClient http) {
        return S3AsyncClient.builder()
                .region(Region.of(props.getRegion()))
                .credentialsProvider(DefaultCredentialsProvider.create())
                .httpClient(http)
                .build();
    }

    @Bean
    S3Presigner s3Presigner(S3Props props) {
        return S3Presigner.builder()
                .region(Region.of(props.getRegion()))
                .credentialsProvider(DefaultCredentialsProvider.create())
                .build();
    }

    /** High-performance multipart transfers require the async client. */
    @Bean
    S3TransferManager transferManager(S3AsyncClient s3Async) {
        return S3TransferManager.builder()
                .s3Client(s3Async)
                .build();
    }
}