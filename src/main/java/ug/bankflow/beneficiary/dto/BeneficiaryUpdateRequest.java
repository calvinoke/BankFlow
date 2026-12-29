package ug.bankflow.beneficiary.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record BeneficiaryUpdateRequest(

        @NotBlank(message = "Beneficiary nickname is required")
        @Size(
            min = 2,
            max = 60,
            message = "Nickname must be between 2 and 60 characters"
        )
        String nickname

) {
}
