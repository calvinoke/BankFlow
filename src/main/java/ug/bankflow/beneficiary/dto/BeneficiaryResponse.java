package ug.bankflow.beneficiary.dto;

import java.time.Instant;

public record BeneficiaryResponse(

        Long id,

        String nickname,

        Long accountId,

        String accountNumber,

        String accountHolder,

        String accountType,

        String currency,

        Instant createdAt

) {
}
