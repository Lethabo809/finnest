package com.finnest.debt;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DebtPaymentRepository extends JpaRepository<DebtPayment, UUID> {

    List<DebtPayment> findByUserId(UUID userId);

    List<DebtPayment> findByDebtIdAndUserIdOrderByPaidOnDescCreatedAtDesc(UUID debtId, UUID userId);

    Optional<DebtPayment> findByIdAndUserId(UUID id, UUID userId);
}
