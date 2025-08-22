package com.example.s3demo.service;

import com.example.s3demo.config.props.S3Props;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.PresignedPutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;
import software.amazon.awssdk.transfer.s3.S3TransferManager;
import software.amazon.awssdk.transfer.s3.model.UploadFileRequest;
import software.amazon.awssdk.transfer.s3.progress.LoggingTransferListener;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class S3StorageService {
    private final S3Client s3;
    private final S3Presigner presigner;
    private final S3TransferManager tm; // optional
    private final S3Props props;

    public String uploadSmall(MultipartFile file, String keyPrefix) throws IOException {
        String key = buildKey(keyPrefix, file.getOriginalFilename());
        PutObjectRequest put = PutObjectRequest.builder()
                .bucket(props.getBucket())
                .key(key)
                .contentType(file.getContentType() != null ? file.getContentType() : MediaType.APPLICATION_OCTET_STREAM_VALUE)
                .build();

        s3.putObject(put, RequestBody.fromInputStream(file.getInputStream(), file.getSize()));
        return key;
    }

    /** Uses the TransferManager for large files using a temp file. */
    public String uploadLarge(MultipartFile file, String keyPrefix) throws IOException {
        String key = buildKey(keyPrefix, file.getOriginalFilename());
        Path temp = Files.createTempFile("s3-upload-", "-" + file.getOriginalFilename());
        file.transferTo(temp);

        UploadFileRequest req = UploadFileRequest.builder()
                .putObjectRequest(b -> b.bucket(props.getBucket()).key(key).contentType(file.getContentType()))
                .source(temp)
                .addTransferListener(LoggingTransferListener.create())
                .build();

        tm.uploadFile(req).completionFuture().join();
        Files.deleteIfExists(temp);
        return key;
    }

    public List<String> list(String prefix, int max) {
        ListObjectsV2Request req = ListObjectsV2Request.builder()
                .bucket(props.getBucket())
                .prefix(prefix == null ? "" : prefix)
                .maxKeys(max <= 0 ? 100 : max)
                .build();
        ListObjectsV2Response resp = s3.listObjectsV2(req);
        return resp.contents().stream().map(S3Object::key).toList();
    }

    public byte[] download(String key) {
        GetObjectRequest get = GetObjectRequest.builder().bucket(props.getBucket()).key(key).build();
        ResponseBytes<GetObjectResponse> bytes = s3.getObjectAsBytes(get);
        return bytes.asByteArray();
    }

    public void delete(String key) {
        s3.deleteObject(DeleteObjectRequest.builder().bucket(props.getBucket()).key(key).build());
    }

    public PresignedPutObjectRequest presignPut(String key, String contentType, long minutes) {
        PutObjectRequest putReq = PutObjectRequest.builder()
                .bucket(props.getBucket())
                .key(key)
                .contentType(contentType)
                .build();

        PutObjectPresignRequest presign = PutObjectPresignRequest.builder()
                .signatureDuration(Duration.ofMinutes(minutes <= 0 ? 10 : minutes))
                .putObjectRequest(putReq)
                .build();

        return presigner.presignPutObject(presign);
    }

    private String buildKey(String keyPrefix, String originalFilename) {
        String safeName = (originalFilename == null || originalFilename.isBlank()) ? "file.bin" : originalFilename.replace(" ", "_");
        String id = UUID.randomUUID().toString();
        String base = (keyPrefix != null && !keyPrefix.isBlank()) ? keyPrefix.replaceAll("^/+|/+$", "") + "/" : "";
        return base + id + "-" + safeName;
    }
}