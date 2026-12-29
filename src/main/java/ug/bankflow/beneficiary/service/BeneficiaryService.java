package ug.bankflow.beneficiary.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import ug.bankflow.account.entity.AccountStatus;
import ug.bankflow.account.entity.BankAccount;
import ug.bankflow.account.repository.BankAccountRepository;

import ug.bankflow.auth.repository.UserRepository;
import ug.bankflow.auth.user.User;
import ug.bankflow.beneficiary.dto.BeneficiaryRequest;
import ug.bankflow.beneficiary.dto.BeneficiaryResponse;
import ug.bankflow.beneficiary.dto.BeneficiaryUpdateRequest;
import ug.bankflow.beneficiary.entity.Beneficiary;
import ug.bankflow.beneficiary.repository.BeneficiaryRepository;

@Service
@Transactional
public class BeneficiaryService {

    private final BeneficiaryRepository beneficiaryRepository;
    private final BankAccountRepository accountRepository;
    private final UserRepository userRepository;

    public BeneficiaryService(
            BeneficiaryRepository beneficiaryRepository,
            BankAccountRepository accountRepository,
            UserRepository userRepository
    ) {
        this.beneficiaryRepository = beneficiaryRepository;
        this.accountRepository = accountRepository;
        this.userRepository = userRepository;
    }

    // ==================== ADD BENEFICIARY ====================

    public BeneficiaryResponse addBeneficiary(
            String email,
            BeneficiaryRequest request
    ) {
        User user = getActiveUser(email);

        BankAccount account = accountRepository
                .findById(request.accountId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Beneficiary account not found"
                ));

        // Prevent users from adding their own accounts.
        if (account.getUser().getId().equals(user.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "You cannot add your own account as a beneficiary"
            );
        }

        // Only active accounts can receive transfers.
        if (account.getStatus() != AccountStatus.ACTIVE) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only active accounts can be added as beneficiaries"
            );
        }

        // Prevent duplicate beneficiaries.
        if (beneficiaryRepository
                .existsByUser_IdAndBeneficiaryAccount_Id(
                        user.getId(),
                        account.getId()
                )) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This account is already saved as a beneficiary"
            );
        }

        Beneficiary beneficiary = new Beneficiary(
                user,
                account,
                request.nickname().trim()
        );

        Beneficiary saved = beneficiaryRepository.save(beneficiary);

        return mapToResponse(saved);
    }

    // ==================== LIST BENEFICIARIES ====================

    @Transactional(readOnly = true)
    public List<BeneficiaryResponse> getMyBeneficiaries(String email) {

        User user = getActiveUser(email);

        return beneficiaryRepository
                .findAllByUser_IdOrderByCreatedAtDesc(user.getId())
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // ==================== GET BENEFICIARY DETAILS ====================

    @Transactional(readOnly = true)
    public BeneficiaryResponse getBeneficiary(
            String email,
            Long beneficiaryId
    ) {
        User user = getActiveUser(email);

        Beneficiary beneficiary = findOwnedBeneficiary(
                beneficiaryId,
                user.getId()
        );

        return mapToResponse(beneficiary);
    }

    // ==================== UPDATE BENEFICIARY ====================

    public BeneficiaryResponse updateBeneficiary(
            String email,
            Long beneficiaryId,
            BeneficiaryUpdateRequest request
    ) {
        User user = getActiveUser(email);

        Beneficiary beneficiary = findOwnedBeneficiary(
                beneficiaryId,
                user.getId()
        );

        beneficiary.setNickname(request.nickname().trim());

        Beneficiary updated = beneficiaryRepository.save(beneficiary);

        return mapToResponse(updated);
    }

    // ==================== DELETE BENEFICIARY ====================

    public void deleteBeneficiary(
            String email,
            Long beneficiaryId
    ) {
        User user = getActiveUser(email);

        Beneficiary beneficiary = findOwnedBeneficiary(
                beneficiaryId,
                user.getId()
        );

        beneficiaryRepository.delete(beneficiary);
    }

    // ==================== HELPER METHODS ====================

    private User getActiveUser(String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found"
                ));

        if (!user.isEnabled() || user.isDeleted()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Your account is not active"
            );
        }

        return user;
    }

    private Beneficiary findOwnedBeneficiary(
            Long beneficiaryId,
            Long userId
    ) {
        return beneficiaryRepository
                .findByIdAndUser_Id(beneficiaryId, userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Beneficiary not found"
                ));
    }

    private BeneficiaryResponse mapToResponse(
            Beneficiary beneficiary
    ) {
        BankAccount account = beneficiary.getBeneficiaryAccount();

        return new BeneficiaryResponse(
                beneficiary.getId(),
                beneficiary.getNickname(),
                account.getId(),
                account.getAccountNumber(),
                account.getUser().getFullName(),
                account.getAccountType().name(),
                account.getCurrency(),
                beneficiary.getCreatedAt()
        );
    }
}
