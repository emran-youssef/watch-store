package com.eyatrooz.watch_store.common.idempotency;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface IdempotencyKeyRepository extends JpaRepository<IdempotencyKey, Long> {

    // Finds the saved key, to check if this order was already placed
    Optional<IdempotencyKey> findByIdempotencyKey(UUID idempotencyKey);
}
