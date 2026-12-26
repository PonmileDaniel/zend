package com.fintech.zend.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.fintech.zend.model.idempotency.IdempotencyKey;

public interface IdempotencyKeyRepository extends JpaRepository<IdempotencyKey, Long> {
    Optional<IdempotencyKey> findByUserIdAndIdempotencyKey(
            Long userId,
            String idempotencyKey);

    @Modifying(flushAutomatically = true)
    @Query(value = """
        INSERT INTO idempotency_key (
            user_id,
            idempotency_key,
            request_hash,
            status,
            created_at
        )
        VALUES (
            :userId,
            :key,
            :requestHash,
            'PROCESSING',
            CURRENT_TIMESTAMP
        )
        ON CONFLICT (user_id, idempotency_key)
        DO NOTHING
        """, nativeQuery= true)
    int registerKey(
            @Param("userId") Long userId,
            @Param("key") String key,
            @Param("requestHash") String requestHash
    );

    @Modifying(flushAutomatically=true)
    @Query(value = """
        UPDATE idempotency_key
        SET status = 'COMPLETED',
            response_body = :responseBody,
            transaction_reference = :reference,
            completed_at = CURRENT_TIMESTAMP
        WHERE user_id = :userId
            AND idempotency_key = :key
            AND status = 'PROCESSING'
        """, nativeQuery=true)
    int completeKey(
        @Param("userId") Long userId,
        @Param("key") String key,
        @Param("responseBody") String responseBody,
        @Param("reference") String reference
    );
}
