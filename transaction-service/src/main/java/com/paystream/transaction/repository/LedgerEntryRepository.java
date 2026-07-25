package com.paystream.transaction.repository;

import com.paystream.transaction.entity.LedgerEntry;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface LedgerEntryRepository extends JpaRepository<LedgerEntry, UUID> {


    boolean existsByPaymentId(UUID paymentId);

    Optional<LedgerEntry> findByPaymentId(UUID paymentId);


    @Query("select l.paymentId as paymentId,l.amount as amount, l.currency as currency, l.status as status, l.createdAt as createdAt"+
            " FROM LedgerEntry l where l.fromAccountId = :id or l.toAccountId = :id order by l.createdAt DESC")
    List<LedgerSummary> findHistoryByAccount(@Param("id")  UUID accountId, Pageable pageable);


    @Query("select COALESCE(sum(l.amount),0) from LegerEntry l where l.fromAccountId = :id and l.createdAt between :from and :to")
    BigDecimal sumOutgoingBetween(@Param("id") UUID accountId, @Param("from") Instant fromDate, @Param("to") Instant toDate);

    interface LedgerSummary {
        UUID        getPaymentId();
        BigDecimal getAmount();
        String      getCurrency();
        String      getStatus();
        Instant getCreatedAt();
    }
}

