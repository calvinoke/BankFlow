package ug.bankflow.auth.controller;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import ug.bankflow.auth.dto.ProfilePhotoResponse;
import ug.bankflow.auth.dto.UserMessageResponse;
import ug.bankflow.auth.service.ProfilePhotoService;

@RestController
@RequestMapping("/api/v1/users/me/photo")
@ConditionalOnProperty(
        prefix = "bankflow.storage.r2",
        name = "enabled",
        havingValue = "true",
        matchIfMissing = false
)
public class UserPhotoController {

    private final ProfilePhotoService profilePhotoService;

    public UserPhotoController(
            ProfilePhotoService profilePhotoService) {

        this.profilePhotoService = profilePhotoService;
    }

    /**
     * Upload or replace the authenticated user's profile photograph.
     */
    @PutMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ProfilePhotoResponse uploadPhoto(
            @AuthenticationPrincipal UserDetails principal,
            @RequestParam("file") MultipartFile file) {

        return profilePhotoService.upload(
                principal.getUsername(),
                file
        );
    }

    /**
     * Retrieve the authenticated user's profile photograph
     * using a temporary signed URL.
     */
    @GetMapping
    public ProfilePhotoResponse getPhoto(
            @AuthenticationPrincipal UserDetails principal) {

        return profilePhotoService.getMyPhoto(
                principal.getUsername()
        );
    }

    /**
     * Delete the authenticated user's profile photograph.
     */
    @DeleteMapping
    public UserMessageResponse deletePhoto(
            @AuthenticationPrincipal UserDetails principal) {

        return profilePhotoService.deleteMyPhoto(
                principal.getUsername()
        );
    }
}