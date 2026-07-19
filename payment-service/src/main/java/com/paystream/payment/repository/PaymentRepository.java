package com.paystream.payment.repository;

import com.paystream.payment.entity.Payment;
import io.lettuce.core.dynamic.annotation.Param;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PaymentRepository extends JpaRepository<Payment,UUID> {

    Optional<Payment> findByIdempotencyKey(String idempotencyKey);

    List<Payment> findByFromAccountIdOrderByCreatedAtDesc(UUID fromAccountId);
    List<Payment> findByStatus(Payment.PaymentStatus status);
    long countByStatus(Payment.PaymentStatus status);

    @Query("select p from Payment p where p.id=:id and p.toAccountId=:accountId")
    Optional<Payment> findByIdAndAccountId(@Param("id") UUID id, @Param("accountId") UUID accountId);
}
