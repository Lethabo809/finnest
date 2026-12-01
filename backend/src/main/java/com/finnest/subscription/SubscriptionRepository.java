package com.finnest.subscription;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SubscriptionRepository extends JpaRepository<Subscription, UUID> {

    Optional<Subscription> findByIdAndUserId(UUID id, UUID userId);

    List<Subscription> findByUserIdOrderByCreatedAtDesc(UUID userId);

    List<Subscription> findByUserIdAndStatusOrderByCreatedAtDesc(UUID userId, SubscriptionStatus status);
}
