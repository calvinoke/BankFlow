package ug.bankflow.auth.service;

import java.io.IOException;
import java.time.Instant;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import ug.bankflow.auth.dto.ProfilePhotoResponse;
import ug.bankflow.auth.dto.UserMessageResponse;
import ug.bankflow.auth.repository.UserRepository;
import ug.bankflow.auth.storage.R2StorageProperties;
import ug.bankflow.auth.storage.StorageService;
import ug.bankflow.auth.user.User;

@Service
@ConditionalOnProperty(
        prefix = "bankflow.storage.r2",
        name = "enabled",
        havingValue = "true",
        matchIfMissing = false
)
public class ProfilePhotoService {

    private static final Logger log =
            LoggerFactory.getLogger(ProfilePhotoService.class);

    private final UserRepository userRepository;
    private final StorageService storageService;
    private final R2StorageProperties properties;

    public ProfilePhotoService(
            UserRepository userRepository,
            StorageService storageService,
            R2StorageProperties properties) {

        this.userRepository = userRepository;
        this.storageService = storageService;
        this.properties = properties;
    }

    @Transactional
    public ProfilePhotoResponse upload(
            String email,
            MultipartFile file) {

        User user = findActiveUser(email);

        ValidatedPhoto photo = validatePhoto(file);

        String previousKey = user.getProfilePhotoKey();

        String extension = extensionFor(photo.contentType());

        String newKey = "profile-photos/"
                + user.getId()
                + "/"
                + UUID.randomUUID()
                + extension;

        boolean synchronizationRegistered = false;

        try {

            // Upload the new object before changing the database.
            storageService.upload(
                    newKey,
                    photo.bytes(),
                    photo.contentType());

            String photoUrl = storageService.createPresignedGetUrl(
                    newKey,
                    properties.getPresignedUrlTtl());

            Instant now = Instant.now();

            user.setProfilePhotoKey(newKey);
            user.setProfilePhotoContentType(photo.contentType());
            user.setProfilePhotoSize((long) photo.bytes().length);
            user.setProfilePhotoUpdatedAt(now);

            userRepository.save(user);

            synchronizationRegistered =
                    registerUploadLifecycle(newKey, previousKey);

            return new ProfilePhotoResponse(
                    photoUrl,
                    photo.contentType(),
                    photo.bytes().length,
                    now,
                    now.plus(properties.getPresignedUrlTtl()));

        } catch (RuntimeException exception) {

            if (!synchronizationRegistered) {
                deleteSafely(newKey);
            }

            throw exception;
        }
    }

    @Transactional(readOnly = true)
    public ProfilePhotoResponse getMyPhoto(String email) {

        User user = findActiveUser(email);

        if (user.getProfilePhotoKey() == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "No profile photograph has been uploaded");
        }

        String photoUrl = storageService.createPresignedGetUrl(
                user.getProfilePhotoKey(),
                properties.getPresignedUrlTtl());

        Instant expiresAt =
                Instant.now().plus(properties.getPresignedUrlTtl());

        return new ProfilePhotoResponse(
                photoUrl,
                user.getProfilePhotoContentType(),
                user.getProfilePhotoSize(),
                user.getProfilePhotoUpdatedAt(),
                expiresAt);
    }

    @Transactional
    public UserMessageResponse deleteMyPhoto(String email) {

        User user = findActiveUser(email);

        String oldKey = user.getProfilePhotoKey();

        if (oldKey == null) {
            return new UserMessageResponse(
                    "No profile photograph exists.");
        }

        user.setProfilePhotoKey(null);
        user.setProfilePhotoContentType(null);
        user.setProfilePhotoSize(null);
        user.setProfilePhotoUpdatedAt(null);

        userRepository.save(user);

        deleteAfterCommit(oldKey);

        return new UserMessageResponse(
                "Profile photograph deleted successfully.");
    }

    private User findActiveUser(String email) {

        return userRepository
                .findByEmailIgnoreCaseAndDeletedAtIsNull(email)
                .filter(User::isEnabled)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Active user account not found"));
    }

    private ValidatedPhoto validatePhoto(MultipartFile file) {

        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Please select a photograph");
        }

        if (file.getSize() > properties.getProfilePhotoMaxSizeBytes()) {
            throw new ResponseStatusException(
                    HttpStatus.PAYLOAD_TOO_LARGE,
                    "Profile photograph exceeds the maximum allowed size");
        }

        try {

            byte[] bytes = file.getBytes();

            String detectedType = detectImageType(bytes);

            if (detectedType == null) {
                throw new ResponseStatusException(
                        HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                        "Only valid JPEG, PNG and WebP images are supported");
            }

            String declaredType = file.getContentType();

            if (declaredType != null
                    && !declaredType.isBlank()
                    && !"application/octet-stream".equalsIgnoreCase(declaredType)
                    && !detectedType.equalsIgnoreCase(declaredType)) {

                throw new ResponseStatusException(
                        HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                        "Image content does not match the declared content type");
            }

            return new ValidatedPhoto(bytes, detectedType);

        } catch (IOException exception) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Unable to read uploaded photograph",
                    exception);
        }
    }

    private String detectImageType(byte[] bytes) {

        if (bytes == null) {
            return null;
        }

        // JPEG signature
        if (bytes.length >= 3
                && (bytes[0] & 0xFF) == 0xFF
                && (bytes[1] & 0xFF) == 0xD8
                && (bytes[2] & 0xFF) == 0xFF) {

            return "image/jpeg";
        }

        // PNG signature
        if (bytes.length >= 8
                && (bytes[0] & 0xFF) == 0x89
                && bytes[1] == 0x50
                && bytes[2] == 0x4E
                && bytes[3] == 0x47
                && bytes[4] == 0x0D
                && bytes[5] == 0x0A
                && bytes[6] == 0x1A
                && bytes[7] == 0x0A) {

            return "image/png";
        }

        // WebP signature: RIFF....WEBP
        if (bytes.length >= 12
                && bytes[0] == 'R'
                && bytes[1] == 'I'
                && bytes[2] == 'F'
                && bytes[3] == 'F'
                && bytes[8] == 'W'
                && bytes[9] == 'E'
                && bytes[10] == 'B'
                && bytes[11] == 'P') {

            return "image/webp";
        }

        return null;
    }

    private String extensionFor(String contentType) {

        return switch (contentType) {
            case "image/jpeg" -> ".jpg";
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            default -> throw new IllegalArgumentException(
                    "Unsupported image content type");
        };
    }

    private boolean registerUploadLifecycle(
            String newKey,
            String previousKey) {

        if (!TransactionSynchronizationManager.isSynchronizationActive()) {

            if (previousKey != null) {
                deleteSafely(previousKey);
            }

            return false;
        }

        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {

                    @Override
                    public void afterCommit() {

                        if (previousKey != null) {
                            deleteSafely(previousKey);
                        }
                    }

                    @Override
                    public void afterCompletion(int status) {

                        if (status != STATUS_COMMITTED) {
                            deleteSafely(newKey);
                        }
                    }
                });

        return true;
    }

    private void deleteAfterCommit(String objectKey) {

        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            deleteSafely(objectKey);
            return;
        }

        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {

                    @Override
                    public void afterCommit() {
                        deleteSafely(objectKey);
                    }
                });
    }

    private void deleteSafely(String objectKey) {

        try {
            storageService.delete(objectKey);
        } catch (RuntimeException exception) {
            log.warn(
                    "Could not delete R2 object {}. It may require cleanup.",
                    objectKey,
                    exception);
        }
    }

    private record ValidatedPhoto(
            byte[] bytes,
            String contentType) {
    }
}
