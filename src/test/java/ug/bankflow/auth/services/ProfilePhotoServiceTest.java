package ug.bankflow.auth.services;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

import ug.bankflow.auth.dto.ProfilePhotoResponse;
import ug.bankflow.auth.repository.UserRepository;
import ug.bankflow.auth.service.ProfilePhotoService;
import ug.bankflow.auth.user.User;
import ug.bankflow.auth.storage.R2StorageProperties;
import ug.bankflow.auth.storage.StorageService;

@ExtendWith(MockitoExtension.class)
class ProfilePhotoServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private StorageService storageService;

    private ProfilePhotoService profilePhotoService;

    private User user;

    private final byte[] validPng = {
            (byte) 0x89,
            0x50,
            0x4E,
            0x47,
            0x0D,
            0x0A,
            0x1A,
            0x0A
    };

    @BeforeEach
    void setUp() {

        R2StorageProperties properties = new R2StorageProperties();

        properties.setProfilePhotoMaxSizeBytes(5 * 1024 * 1024);
        properties.setPresignedUrlTtl(
                java.time.Duration.ofMinutes(5));

        profilePhotoService = new ProfilePhotoService(
                userRepository,
                storageService,
                properties);

        user = new User();

        ReflectionTestUtils.setField(user, "id", 25L);

        user.setEmail("customer@example.com");
        user.setEnabled(true);
        user.setEmailVerified(true);

        when(userRepository.findByEmailIgnoreCaseAndDeletedAtIsNull(
                "customer@example.com"))
                .thenReturn(Optional.of(user));

        TransactionSynchronizationManager.initSynchronization();
    }

    @AfterEach
    void tearDown() {

        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @Test
    void shouldUploadProfilePhotoSuccessfully() throws Exception {

        // These stubs are needed only by the successful upload test.
        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(storageService.createPresignedGetUrl(
                anyString(),
                any(java.time.Duration.class)))
                .thenReturn("https://example-presigned-photo-url");

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "profile.png",
                "image/png",
                validPng);

        ProfilePhotoResponse response =
                profilePhotoService.upload(
                        "customer@example.com",
                        file);

        assertNotNull(response);

        assertEquals(
                "image/png",
                response.contentType());

        assertEquals(
                validPng.length,
                response.sizeBytes());

        assertEquals(
                "https://example-presigned-photo-url",
                response.photoUrl());

        assertNotNull(user.getProfilePhotoKey());

        assertTrue(
                user.getProfilePhotoKey()
                        .startsWith("profile-photos/25/"));

        assertEquals(
                "image/png",
                user.getProfilePhotoContentType());

        verify(storageService).upload(
                eq(user.getProfilePhotoKey()),
                eq(validPng),
                eq("image/png"));

        verify(userRepository).save(user);
    }

    @Test
    void shouldRejectInvalidImageContent() {

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "profile.png",
                "image/png",
                new byte[] { 1, 2, 3, 4, 5 });

        assertThrows(
                ResponseStatusException.class,
                () -> profilePhotoService.upload(
                        "customer@example.com",
                        file));

        verify(storageService, never()).upload(
                anyString(),
                any(byte[].class),
                anyString());

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void shouldRejectEmptyFile() {

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "profile.png",
                "image/png",
                new byte[0]);

        assertThrows(
                ResponseStatusException.class,
                () -> profilePhotoService.upload(
                        "customer@example.com",
                        file));

        verify(storageService, never()).upload(
                anyString(),
                any(byte[].class),
                anyString());

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void shouldRejectFileLargerThanMaximumSize() {

        R2StorageProperties properties = new R2StorageProperties();

        properties.setProfilePhotoMaxSizeBytes(4);
        properties.setPresignedUrlTtl(
                java.time.Duration.ofMinutes(5));

        ProfilePhotoService limitedService = new ProfilePhotoService(
                userRepository,
                storageService,
                properties);

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "profile.png",
                "image/png",
                validPng);

        assertThrows(
                ResponseStatusException.class,
                () -> limitedService.upload(
                        "customer@example.com",
                        file));

        verify(storageService, never()).upload(
                anyString(),
                any(byte[].class),
                anyString());

        verify(userRepository, never()).save(any(User.class));
    }
}
