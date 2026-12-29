package ug.bankflow.limit.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import ug.bankflow.auth.repository.UserRepository;
import ug.bankflow.auth.user.User;
import ug.bankflow.limit.dto.SystemTransactionLimitResponse;
import ug.bankflow.limit.dto.SystemTransactionLimitUpdateRequest;
import ug.bankflow.limit.service.AdminSystemTransactionLimitService;

@RestController
@RequestMapping("/api/v1/admin/transaction-limits")
@PreAuthorize("hasRole('ADMIN')")
public class AdminSystemTransactionLimitController {

    private static final Logger log =
            LoggerFactory.getLogger(AdminSystemTransactionLimitController.class);

    private final AdminSystemTransactionLimitService limitService;
    private final UserRepository userRepository;

    public AdminSystemTransactionLimitController(
            AdminSystemTransactionLimitService limitService,
            UserRepository userRepository
    ) {
        this.limitService = limitService;
        this.userRepository = userRepository;
    }

    @GetMapping
    public ResponseEntity<SystemTransactionLimitResponse> getLimits() {

        log.info("Administrator requested system transaction limits.");

        return ResponseEntity.ok(limitService.getLimits());
    }

    @PutMapping
    public ResponseEntity<SystemTransactionLimitResponse> updateLimits(
            @Valid @RequestBody SystemTransactionLimitUpdateRequest request,
            @AuthenticationPrincipal UserDetails principal,
            HttpServletRequest httpRequest
    ) {

        if (principal == null) {
            throw new IllegalStateException(
                    "Authenticated administrator could not be identified."
            );
        }

        User administrator = userRepository
                .findByEmailIgnoreCase(principal.getUsername())
                .orElseThrow(() -> new IllegalStateException(
                        "Authenticated administrator account was not found."
                ));

        log.info(
                "Administrator is updating system transaction limits. User ID: {}",
                administrator.getId()
        );

        SystemTransactionLimitResponse response =
                limitService.updateLimits(
                        request,
                        administrator.getId(),
                        httpRequest
                );

        return ResponseEntity.ok(response);
    }
}
