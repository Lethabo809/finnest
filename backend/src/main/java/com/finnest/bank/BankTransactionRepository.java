package com.finnest.bank;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BankTransactionRepository extends JpaRepository<BankTransaction, UUID> {

    List<BankTransaction> findByUserIdAndTxDateBetweenOrderByTxDateDescCreatedAtDesc(
            UUID userId, LocalDate from, LocalDate to, Pageable pageable);

    @Query("select t.dedupeHash from BankTransaction t where t.userId = :userId and t.dedupeHash in :hashes")
    List<String> findExistingHashes(@Param("userId") UUID userId, @Param("hashes") Collection<String> hashes);
}
