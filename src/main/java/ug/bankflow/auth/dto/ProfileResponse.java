package ug.bankflow.auth.dto;

import java.time.Instant;
import ug.bankflow.auth.user.Role;

public record ProfileResponse(
        Long id,
        String fullName,
        String email,
        Role role,
        boolean enabled,
        boolean emailVerified,
        Instant createdAt
) {
}
