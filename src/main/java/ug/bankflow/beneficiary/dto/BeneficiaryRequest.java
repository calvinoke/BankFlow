package ug.bankflow.beneficiary.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record BeneficiaryRequest(

        @NotNull(message = "Beneficiary account ID is required")
        Long accountId,

        @NotBlank(message = "Beneficiary nickname is required")
        @Size(
            min = 2,
            max = 60,
            message = "Nickname must be between 2 and 60 characters"
        )
        String nickname

) {
}
