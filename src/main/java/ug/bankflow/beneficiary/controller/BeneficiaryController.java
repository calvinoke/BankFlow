package ug.bankflow.beneficiary.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import ug.bankflow.beneficiary.dto.BeneficiaryRequest;
import ug.bankflow.beneficiary.dto.BeneficiaryResponse;
import ug.bankflow.beneficiary.dto.BeneficiaryUpdateRequest;
import ug.bankflow.beneficiary.service.BeneficiaryService;

@RestController
@RequestMapping("/api/v1/beneficiaries")
@Validated
public class BeneficiaryController {

    private final BeneficiaryService beneficiaryService;

    public BeneficiaryController(
            BeneficiaryService beneficiaryService
    ) {
        this.beneficiaryService = beneficiaryService;
    }

    // ==================== ADD BENEFICIARY ====================

    @PostMapping
    public ResponseEntity<BeneficiaryResponse> addBeneficiary(
            @Valid @RequestBody BeneficiaryRequest request,
            Authentication authentication
    ) {
        BeneficiaryResponse response =
                beneficiaryService.addBeneficiary(
                        authentication.getName(),
                        request
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // ==================== LIST MY BENEFICIARIES ====================

    @GetMapping
    public ResponseEntity<List<BeneficiaryResponse>> getMyBeneficiaries(
            Authentication authentication
    ) {
        return ResponseEntity.ok(
                beneficiaryService.getMyBeneficiaries(
                        authentication.getName()
                )
        );
    }

    // ==================== GET BENEFICIARY DETAILS ====================

    @GetMapping("/{beneficiaryId}")
    public ResponseEntity<BeneficiaryResponse> getBeneficiary(
            @PathVariable Long beneficiaryId,
            Authentication authentication
    ) {
        return ResponseEntity.ok(
                beneficiaryService.getBeneficiary(
                        authentication.getName(),
                        beneficiaryId
                )
        );
    }

    // ==================== UPDATE BENEFICIARY ====================

    @PutMapping("/{beneficiaryId}")
    public ResponseEntity<BeneficiaryResponse> updateBeneficiary(
            @PathVariable Long beneficiaryId,
            @Valid @RequestBody BeneficiaryUpdateRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(
                beneficiaryService.updateBeneficiary(
                        authentication.getName(),
                        beneficiaryId,
                        request
                )
        );
    }

    // ==================== DELETE BENEFICIARY ====================

    @DeleteMapping("/{beneficiaryId}")
    public ResponseEntity<Void> deleteBeneficiary(
            @PathVariable Long beneficiaryId,
            Authentication authentication
    ) {
        beneficiaryService.deleteBeneficiary(
                authentication.getName(),
                beneficiaryId
        );

        return ResponseEntity.noContent().build();
    }
}
