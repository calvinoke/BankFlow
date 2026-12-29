package ug.bankflow.auth.controller;

import jakarta.validation.Valid;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import ug.bankflow.auth.dto.ChangePasswordRequest;
import ug.bankflow.auth.dto.CloseAccountRequest;
import ug.bankflow.auth.dto.ProfileResponse;
import ug.bankflow.auth.dto.UpdateProfileRequest;
import ug.bankflow.auth.dto.UserMessageResponse;
import ug.bankflow.auth.service.UserService;

@RestController
@RequestMapping("/api/v1/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/me")
    public ProfileResponse getMyProfile(
            @AuthenticationPrincipal UserDetails principal) {

        return userService.getMyProfile(principal.getUsername());
    }

    @PutMapping("/me")
    public ProfileResponse updateMyProfile(
            @AuthenticationPrincipal UserDetails principal,
            @Valid @RequestBody UpdateProfileRequest request) {

        return userService.updateMyProfile(
                principal.getUsername(), request);
    }

    @PatchMapping("/me/password")
    public UserMessageResponse changeMyPassword(
            @AuthenticationPrincipal UserDetails principal,
            @Valid @RequestBody ChangePasswordRequest request) {

        return userService.changeMyPassword(
                principal.getUsername(), request);
    }

    @DeleteMapping("/me")
    public UserMessageResponse closeMyAccount(
            @AuthenticationPrincipal UserDetails principal,
            @Valid @RequestBody CloseAccountRequest request) {

        return userService.closeMyAccount(
                principal.getUsername(), request);
    }
}
