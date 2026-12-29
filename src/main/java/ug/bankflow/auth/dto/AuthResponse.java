package ug.bankflow.auth.dto;

import ug.bankflow.auth.user.Role;

public record AuthResponse(
        String message,
        String tokenType,
        String accessToken,
        String refreshToken,
        long expiresIn,
        Long userId,
        String fullName,
        String email,
        Role role
) {
}