package ug.bankflow.auth.dto;

import jakarta.validation.constraints.NotBlank;

public record CloseAccountRequest(

        @NotBlank(message = "Password is required to close your account")
        String password

) {
}
