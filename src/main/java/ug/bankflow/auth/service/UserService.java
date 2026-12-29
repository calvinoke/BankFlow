package ug.bankflow.auth.service;

import java.time.Instant;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import ug.bankflow.auth.dto.ChangePasswordRequest;
import ug.bankflow.auth.dto.CloseAccountRequest;
import ug.bankflow.auth.dto.ProfileResponse;
import ug.bankflow.auth.dto.UpdateProfileRequest;
import ug.bankflow.auth.dto.UserMessageResponse;

import ug.bankflow.auth.repository.AuthTokenRepository;
import ug.bankflow.auth.repository.UserRepository;

import ug.bankflow.auth.security.AuthToken;

import ug.bankflow.auth.user.Role;
import ug.bankflow.auth.user.User;

@Service
public class UserService {

    private static final String REFRESH = "REFRESH";
    private static final String RESET = "PASSWORD_RESET";
    private static final String VERIFY = "EMAIL_VERIFICATION";

    private final UserRepository userRepository;
    private final AuthTokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(
            UserRepository userRepository,
            AuthTokenRepository tokenRepository,
            PasswordEncoder passwordEncoder) {

        this.userRepository = userRepository;
        this.tokenRepository = tokenRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public ProfileResponse getMyProfile(String email) {

        User user = findActiveUser(email);

        return toProfileResponse(user);
    }

    @Transactional
    public ProfileResponse updateMyProfile(
            String email,
            UpdateProfileRequest request) {

        User user = findActiveUser(email);

        user.setFullName(request.fullName().trim());

        return toProfileResponse(userRepository.save(user));
    }

    @Transactional
    public UserMessageResponse changeMyPassword(
            String email,
            ChangePasswordRequest request) {

        User user = findActiveUser(email);

        if (!passwordEncoder.matches(
                request.currentPassword(),
                user.getPasswordHash())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Current password is incorrect");
        }

        if (passwordEncoder.matches(
                request.newPassword(),
                user.getPasswordHash())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "New password must be different from current password");
        }

        user.setPasswordHash(
                passwordEncoder.encode(request.newPassword()));

        userRepository.save(user);

        revokeTokens(user);

        return new UserMessageResponse(
                "Password changed successfully. Please log in again.");
    }

    @Transactional
    public UserMessageResponse closeMyAccount(
            String email,
            CloseAccountRequest request) {

        User user = findActiveUser(email);

        if (!passwordEncoder.matches(
                request.password(),
                user.getPasswordHash())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Password is incorrect");
        }

        closeAccount(user);

        return new UserMessageResponse(
                "Your account has been closed successfully.");
    }

    @Transactional
    public void closeAccount(User user) {

        if (user.getRole() == Role.ADMIN
                && user.isEnabled()
                && user.getDeletedAt() == null
                && userRepository.countByRoleAndEnabledTrueAndDeletedAtIsNull(
                        Role.ADMIN) <= 1) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "The last enabled administrator cannot be closed");
        }

        user.setEnabled(false);
        user.setDeletedAt(Instant.now());

        userRepository.save(user);

        revokeTokens(user);
    }

    @Transactional
    public void revokeTokens(User user) {

        tokenRepository
                .findByUser_IdAndTokenTypeAndConsumedAtIsNull(
                        user.getId(), REFRESH)
                .forEach(this::consume);

        tokenRepository
                .findByUser_IdAndTokenTypeAndConsumedAtIsNull(
                        user.getId(), RESET)
                .forEach(this::consume);

        tokenRepository
                .findByUser_IdAndTokenTypeAndConsumedAtIsNull(
                        user.getId(), VERIFY)
                .forEach(this::consume);
    }

    private void consume(AuthToken token) {
        token.setConsumedAt(Instant.now());
    }

    private User findActiveUser(String email) {

        return userRepository
                .findByEmailIgnoreCaseAndDeletedAtIsNull(email)
                .filter(User::isEnabled)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Active user account not found"));
    }

    public ProfileResponse toProfileResponse(User user) {

        return new ProfileResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole(),
                user.isEnabled(),
                user.isEmailVerified(),
                user.getCreatedAt());
    }
}
