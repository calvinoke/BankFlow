package ug.bankflow.auth.storage;

import java.time.Duration;

public interface StorageService {

    void upload(
            String objectKey,
            byte[] content,
            String contentType);

    void delete(String objectKey);

    String createPresignedGetUrl(
            String objectKey,
            Duration duration);
}