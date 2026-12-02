package com.finnest.debt;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DebtRepository extends JpaRepository<Debt, UUID> {

    List<Debt> findByUserIdOrderByCreatedAtDesc(UUID userId);

    Optional<Debt> findByIdAndUserId(UUID id, UUID userId);
}
