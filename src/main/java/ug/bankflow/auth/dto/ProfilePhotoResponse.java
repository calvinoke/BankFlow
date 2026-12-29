package ug.bankflow.auth.dto;

import java.time.Instant;

public record ProfilePhotoResponse(
        String photoUrl,
        String contentType,
        long sizeBytes,
        Instant updatedAt,
        Instant urlExpiresAt
) {
}