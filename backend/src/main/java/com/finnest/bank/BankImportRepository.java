package com.finnest.bank;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BankImportRepository extends JpaRepository<BankImport, UUID> {

    Optional<BankImport> findByIdAndUserId(UUID id, UUID userId);

    List<BankImport> findByUserIdOrderByCreatedAtDesc(UUID userId);
}
