package ug.bankflow.auth.dto;

import jakarta.validation.constraints.NotNull;
import ug.bankflow.auth.user.Role;

public record UpdateRoleRequest(

        @NotNull(message = "Role is required")
        Role role

) {
}
