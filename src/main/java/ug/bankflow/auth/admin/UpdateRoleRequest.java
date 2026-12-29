package ug.bankflow.auth.admin;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record UpdateRoleRequest(
        @NotBlank
        @Pattern(regexp = "CUSTOMER|ADMIN")
        String role
) {}
