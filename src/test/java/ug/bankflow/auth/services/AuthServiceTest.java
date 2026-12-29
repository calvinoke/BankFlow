package ug.bankflow.auth.services;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import ug.bankflow.auth.dto.RegisterRequest;
import ug.bankflow.auth.repository.AuthTokenRepository;
import ug.bankflow.auth.repository.UserRepository;
import ug.bankflow.auth.security.AuthToken;
import ug.bankflow.auth.security.JwtService;
import ug.bankflow.auth.service.AuthEmailService;
import ug.bankflow.auth.service.AuthService;
import ug.bankflow.auth.user.Role;
import ug.bankflow.auth.user.User;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private AuthTokenRepository tokenRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private UserDetailsService userDetailsService;

    @Mock
    private JwtService jwtService;

    @Mock
    private AuthEmailService emailService;

    private AuthService authService;

    @BeforeEach
    void setUp() {

        authService = new AuthService(
                userRepository,
                tokenRepository,
                passwordEncoder,
                authenticationManager,
                userDetailsService,
                jwtService,
                emailService,
                7,
                15,
                24
        );
    }

    @Test
    void registrationCreatesUnverifiedUser() {

        when(userRepository.existsByEmailIgnoreCase(
                "customer@example.com"))
                .thenReturn(false);

        when(passwordEncoder.encode("StrongPassword123!"))
                .thenReturn("encoded-password");

        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(tokenRepository.save(any(AuthToken.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var response = authService.register(
                new RegisterRequest(
                        "Test Customer",
                        "Customer@Example.com",
                        "StrongPassword123!"
                )
        );

        assertNotNull(response);

        verify(userRepository).save(argThat(user ->
                user.getEmail().equals("customer@example.com")
                        && user.getRole() == Role.USER
                        && !user.isEmailVerified()
                        && user.isEnabled()
                        && user.getPasswordHash()
                                .equals("encoded-password")
        ));

        verify(tokenRepository).save(any(AuthToken.class));

        verify(emailService).sendVerificationEmail(
                eq("customer@example.com"),
                anyString()
        );
    }

    @Test
    void registrationRejectsDuplicateEmail() {

        when(userRepository.existsByEmailIgnoreCase(
                "customer@example.com"))
                .thenReturn(true);

        assertThrows(
                ResponseStatusException.class,
                () -> authService.register(
                        new RegisterRequest(
                                "Test Customer",
                                "customer@example.com",
                                "StrongPassword123!"
                        )
                )
        );

        verify(userRepository, never()).save(any(User.class));

        verify(emailService, never())
                .sendVerificationEmail(anyString(), anyString());
    }
}
