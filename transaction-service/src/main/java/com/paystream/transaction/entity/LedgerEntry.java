package com.paystream.transaction.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name="ledger_entries",
        indexes = {
                @Index(name = "idx_ledger_from", columnList = "from_account_id"),
                @Index(name = "idx_ledger_to", columnList = "to_account_id"),
                @Index(name="idx_ledger_pid", columnList = "payment_id", unique = true)
        }
)
@EntityListeners(AuditingEntityListener.class)
@Data@Builder@NoArgsConstructor@AllArgsConstructor
public class LedgerEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true)
    private UUID paymentId;

    @Column(nullable = false)
    private UUID fromAccountId;

    @Column(nullable = false)
    private UUID toAccountId;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency;
    @Column(nullable = false)
    private EntryStatus status;


    private String kafkaTopic;
    private Integer kafkaPartition;
    private Long kafkaOffset;

    @CreatedDate
    @Column(nullable = false, updatable = false)
    private Instant createdAt;


    public enum EntryStatus { COMPLETED, REVERSED, DISPUTED}
}
