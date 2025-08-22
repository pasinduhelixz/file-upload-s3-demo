package com.example.s3demo.web;


import com.example.s3demo.config.props.S3Props;
import com.example.s3demo.service.S3StorageService;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.services.s3.presigner.model.PresignedPutObjectRequest;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/files")
@RequiredArgsConstructor
@Validated
public class S3Controller {
    private final S3StorageService storage;
    private final S3Props props;

    @PostMapping(path = "", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, Object> upload(@RequestParam("file") MultipartFile file,
                                      @RequestParam(value = "prefix", required = false) String prefix,
                                      @RequestParam(value = "large", defaultValue = "false") boolean large) throws IOException {
        String key = large ? storage.uploadLarge(file, prefix) : storage.uploadSmall(file, prefix);
        Map<String, Object> out = new HashMap<>();
        out.put("key", key);
        if (props.getPublicBaseUrl() != null) {
            out.put("publicUrl", props.getPublicBaseUrl().replace("${app.s3.region}", props.getRegion()) + "/" + key);
        }
        return out;
    }

    @GetMapping("")
    public Map<String, Object> list(@RequestParam(value = "prefix", required = false) String prefix,
                                    @RequestParam(value = "max", defaultValue = "100") int max) {
        return Map.of("items", storage.list(prefix, max));
    }

    @GetMapping("/{key}")
    public ResponseEntity<byte[]> download(@PathVariable("key") String key) {
        byte[] data = storage.download(key);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(key).build().toString())
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(data);
    }

    @DeleteMapping("/{key}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable("key") String key) {
        storage.delete(key);
    }

    @PostMapping("/presign")
    public Map<String, Object> presign(@RequestParam @NotBlank String key,
                                       @RequestParam(defaultValue = MediaType.APPLICATION_OCTET_STREAM_VALUE) String contentType,
                                       @RequestParam(defaultValue = "10") long minutes) {
        PresignedPutObjectRequest p = storage.presignPut(key, contentType, minutes);
        Map<String, Object> out = new HashMap<>();
        out.put("url", p.url().toString());
        out.put("method", p.httpRequest().method().name());
        out.put("headers", p.signedHeaders());
        out.put("expiresAt", p.expiration());
        return out;
    }
}