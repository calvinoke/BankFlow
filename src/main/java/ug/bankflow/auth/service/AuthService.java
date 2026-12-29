package ug.bankflow.auth.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import ug.bankflow.auth.dto.AuthResponse;
import ug.bankflow.auth.dto.ForgotPasswordRequest;
import ug.bankflow.auth.dto.LoginRequest;
import ug.bankflow.auth.dto.MessageResponse;
import ug.bankflow.auth.dto.RegisterRequest;
import ug.bankflow.auth.dto.RegistrationResponse;
import ug.bankflow.auth.dto.ResetPasswordRequest;
import ug.bankflow.auth.dto.TokenRequest;
import ug.bankflow.auth.repository.AuthTokenRepository;
import ug.bankflow.auth.repository.UserRepository;
import ug.bankflow.auth.security.AuthToken;
import ug.bankflow.auth.security.JwtService;
import ug.bankflow.auth.user.Role;
import ug.bankflow.auth.user.User;

@Service
public class AuthService {

    private static final String REFRESH = "REFRESH";
    private static final String RESET = "PASSWORD_RESET";
    private static final String VERIFY = "EMAIL_VERIFICATION";

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final AuthTokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final UserDetailsService userDetailsService;
    private final JwtService jwtService;
    private final AuthEmailService emailService;

    private final long refreshDays;
    private final long resetMinutes;
    private final long verificationHours;

    // Injects repositories, security services and token expiry settings.
    public AuthService(
            UserRepository userRepository,
            AuthTokenRepository tokenRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            UserDetailsService userDetailsService,
            JwtService jwtService,
            AuthEmailService emailService,
            @Value("${bankflow.auth.refresh-token-days:7}") long refreshDays,
            @Value("${bankflow.auth.reset-token-minutes:15}") long resetMinutes,
            @Value("${bankflow.auth.verification-token-hours:24}") long verificationHours) {

        this.userRepository = userRepository;
        this.tokenRepository = tokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.userDetailsService = userDetailsService;
        this.jwtService = jwtService;
        this.emailService = emailService;
        this.refreshDays = refreshDays;
        this.resetMinutes = resetMinutes;
        this.verificationHours = verificationHours;
    }



    // Registers a new user and sends an email verification link.
    @Transactional
    public RegistrationResponse register(RegisterRequest request) {

        String email = normalizeEmail(request.email());

        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "An account with this email already exists");
        }

        User user = new User();
        user.setFullName(request.fullName().trim());
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(Role.USER);
        user.setEnabled(true);
        user.setEmailVerified(false);

        User savedUser = userRepository.save(user);

        String verificationToken = createToken(
                savedUser,
                VERIFY,
                Instant.now().plus(verificationHours, ChronoUnit.HOURS));

        emailService.sendVerificationEmail(
                savedUser.getEmail(),
                verificationToken);

        return new RegistrationResponse(
                "Registration successful. Check your email for verification instructions.");
    }



    // Authenticates a user and generates access and refresh tokens.
    public AuthResponse login(LoginRequest request) {

        String email = normalizeEmail(request.email());

        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            email,
                            request.password()));

        } catch (AuthenticationException exception) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid credentials or account is not eligible to log in");
        }

        User user = userRepository
                .findByEmailIgnoreCaseAndDeletedAtIsNull(email)
                .filter(User::isEnabled)
                .filter(User::isEmailVerified)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Invalid credentials or account is not eligible to log in"));

        return issueSession(user, "Login successful.");
    }


    // Validates a refresh token and generates a new session.
    @Transactional
    public AuthResponse refresh(TokenRequest request) {

        AuthToken oldToken = findValidToken(request.token(), REFRESH);
        User user = oldToken.getUser();

        if (!user.isEnabled()
                || !user.isEmailVerified()
                || user.getDeletedAt() != null) {

            oldToken.setConsumedAt(Instant.now());
            tokenRepository.save(oldToken);

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Account is disabled, closed or not verified");
        }

        oldToken.setConsumedAt(Instant.now());
        tokenRepository.save(oldToken);

        return issueSession(user, "Session refreshed successfully.");
    }

    // Invalidates a refresh token to log the user out.
    @Transactional
    public MessageResponse logout(TokenRequest request) {

        AuthToken token = findValidToken(request.token(), REFRESH);

        token.setConsumedAt(Instant.now());
        tokenRepository.save(token);

        return new MessageResponse("Logged out successfully.");
    }

    // Generates and emails a password-reset token when an eligible account exists.
    @Transactional
    public MessageResponse forgotPassword(ForgotPasswordRequest request) {

        String email = normalizeEmail(request.email());

        userRepository
                .findByEmailIgnoreCaseAndDeletedAtIsNull(email)
                .filter(User::isEnabled)
                .filter(User::isEmailVerified)
                .ifPresent(user -> {

                    consumeActiveTokens(user, RESET);

                    String token = createToken(
                            user,
                            RESET,
                            Instant.now().plus(resetMinutes, ChronoUnit.MINUTES));

                    emailService.sendPasswordResetEmail(
                            user.getEmail(), token);
                });

        return new MessageResponse(
                "If an eligible account exists, password-reset instructions will be sent.");
    }

    
    // Validates a reset token, changes the password and invalidates refresh tokens.
    @Transactional
    public MessageResponse resetPassword(ResetPasswordRequest request) {

        AuthToken token = findValidToken(request.token(), RESET);
        User user = token.getUser();

        if (!user.isEnabled() || user.getDeletedAt() != null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Account is disabled or closed");
        }

        user.setPasswordHash(
                passwordEncoder.encode(request.newPassword()));

        userRepository.save(user);

        token.setConsumedAt(Instant.now());
        tokenRepository.save(token);

        consumeActiveTokens(user, REFRESH);

        return new MessageResponse(
                "Password reset successfully. Please log in again.");
    }

    // Verifies a user's email address using a valid verification token.
    @Transactional
    public MessageResponse verifyEmail(TokenRequest request) {

        AuthToken token = findValidToken(request.token(), VERIFY);
        User user = token.getUser();

        if (!user.isEnabled() || user.getDeletedAt() != null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Account is disabled or closed");
        }

        user.setEmailVerified(true);
        userRepository.save(user);

        token.setConsumedAt(Instant.now());
        tokenRepository.save(token);

        consumeActiveTokens(user, VERIFY);

        return new MessageResponse(
                "Email verified successfully. You can now log in.");
    }

    // Resends an email verification token when verification is still required.
    @Transactional
    public MessageResponse resendVerification(ForgotPasswordRequest request) {

        String email = normalizeEmail(request.email());

        userRepository
                .findByEmailIgnoreCaseAndDeletedAtIsNull(email)
                .filter(User::isEnabled)
                .filter(user -> !user.isEmailVerified())
                .ifPresent(user -> {

                    consumeActiveTokens(user, VERIFY);

                    String token = createToken(
                            user,
                            VERIFY,
                            Instant.now().plus(
                                    verificationHours,
                                    ChronoUnit.HOURS));

                    emailService.sendVerificationEmail(
                            user.getEmail(), token);
                });

        return new MessageResponse(
                "If verification is needed for this account, instructions will be sent.");
    }

    // Creates an access token and refresh token for an authenticated user.
    private AuthResponse issueSession(User user, String message) {

        UserDetails details =
                userDetailsService.loadUserByUsername(user.getEmail());

        String accessToken = jwtService.generateToken(details);

        String refreshToken = createToken(
                user,
                REFRESH,
                Instant.now().plus(refreshDays, ChronoUnit.DAYS));

        return new AuthResponse(
                message,
                "Bearer",
                accessToken,
                refreshToken,
                jwtService.getExpirationMs() / 1000,
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole());
    }

    // Generates a secure random token and stores only its SHA-256 hash.
    private String createToken(
            User user,
            String type,
            Instant expiresAt) {

        byte[] randomBytes = new byte[32];
        SECURE_RANDOM.nextBytes(randomBytes);

        String rawToken = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(randomBytes);

        AuthToken token = new AuthToken();
        token.setUser(user);
        token.setTokenHash(hashToken(rawToken));
        token.setTokenType(type);
        token.setExpiresAt(expiresAt);

        tokenRepository.save(token);

        return rawToken;
    }

    // Finds a token and checks its type, usage status and expiry.
    private AuthToken findValidToken(String rawToken, String type) {

        if (rawToken == null || rawToken.isBlank()) {
            throw invalidToken();
        }

        AuthToken token = tokenRepository
                .findByTokenHashAndTokenTypeAndConsumedAtIsNull(
                        hashToken(rawToken), type)
                .orElseThrow(this::invalidToken);

        if (!token.getExpiresAt().isAfter(Instant.now())) {
            throw invalidToken();
        }

        return token;
    }

    // Marks all unused tokens of a particular type as consumed.
    private void consumeActiveTokens(User user, String type) {

        tokenRepository
                .findByUser_IdAndTokenTypeAndConsumedAtIsNull(
                        user.getId(), type)
                .forEach(token -> token.setConsumedAt(Instant.now()));
    }

    // Converts a raw token into a SHA-256 hash before database lookup or storage.
    private String hashToken(String token) {

        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8));

            return HexFormat.of().formatHex(digest);

        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(
                    "SHA-256 is unavailable", exception);
        }
    }

    // Trims whitespace and converts an email address to lowercase.
    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    // Creates a standard error for invalid, expired or previously used tokens.
    private ResponseStatusException invalidToken() {
        return new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid, expired, or already used token");
    }
}
