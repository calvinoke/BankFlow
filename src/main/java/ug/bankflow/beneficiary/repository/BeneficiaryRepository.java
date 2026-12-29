package ug.bankflow.beneficiary.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import ug.bankflow.beneficiary.entity.Beneficiary;

public interface BeneficiaryRepository
        extends JpaRepository<Beneficiary, Long> {

    List<Beneficiary> findAllByUser_IdOrderByCreatedAtDesc(Long userId);

    Optional<Beneficiary> findByIdAndUser_Id(
            Long beneficiaryId,
            Long userId
    );

    boolean existsByUser_IdAndBeneficiaryAccount_Id(
            Long userId,
            Long accountId
    );

    void deleteByIdAndUser_Id(
            Long beneficiaryId,
            Long userId
    );
}
